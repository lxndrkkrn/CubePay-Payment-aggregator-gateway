package org.example.bank.servicies;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.bank.components.HmacSigner;
import org.example.bank.dto.request.BankPaymentRequestDto;
import org.example.bank.dto.request.BankWebhookDto;
import org.example.bank.dto.response.SubmitPaymentResponseDto;
import org.example.bank.entities.BankTransaction;
import org.example.bank.repositories.BankTransactionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor

public class AcquiringService {

    private final BankTransactionRepository bankTransactionRepository;
    private final RestClient restClient;
    private final HmacSigner hmacSigner;

    @Value("${bank.secret-key:bank_super_secret}")
    private String bankSecretKey;

    @Value("${bank.public-url:http://localhost:8090}")
    private String bankPublicUrl;

    private final Executor delayedExecutor = CompletableFuture.delayedExecutor(2, TimeUnit.SECONDS);

    public SubmitPaymentResponseDto processPayment(BankPaymentRequestDto dto) {
        String cleanCard = dto.cardNumber().replaceAll("\\s+", "");

        if ("4000000000000500".equals(cleanCard)) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Bank core is down");
        }

        BankTransaction tx = new BankTransaction();
        tx.setAmount(dto.amount());
        tx.setCurrency(dto.currency());
        tx.setCallbackUrl(dto.bankResponseUrl());

        if ("4000000000000200".equals(cleanCard)) {
            tx.setStatus("WAITING_3DS");
            bankTransactionRepository.save(tx);
            return new SubmitPaymentResponseDto(bankPublicUrl + "/3ds/" + tx.getUuid(), tx.getUuid());
        }

        bankTransactionRepository.save(tx);

        // Запускаем отложенную отправку вебхука
        CompletableFuture.runAsync(() -> finalizeAutoScenario(tx.getUuid(), cleanCard), delayedExecutor);

        return new SubmitPaymentResponseDto(null, tx.getUuid());
    }

    public void complete3ds(String txUuid, boolean approved) {
        BankTransaction tx = bankTransactionRepository.findByUuid(txUuid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!"WAITING_3DS".equals(tx.getStatus())) return;

        String status = approved ? "SUCCESS" : "FAILED";
        String description = approved ? "3DS Authenticated" : "3DS Authentication Failed";

        updateAndSendWebhook(tx, status, description);
    }

    private void finalizeAutoScenario(String txUuid, String card) {
        BankTransaction tx = bankTransactionRepository.findByUuid(txUuid).orElseThrow();
        switch (card) {
            case "4000000000000201" -> updateAndSendWebhook(tx, "SUCCESS", "Approved");
            case "4000000000000403" -> updateAndSendWebhook(tx, "FAILED", "Insufficient funds");
            default -> updateAndSendWebhook(tx, "FAILED", "Card declined");
        }
    }

    private void updateAndSendWebhook(BankTransaction tx, String status, String description) {
        tx.setStatus(status);
        tx.setDescription(description);
        bankTransactionRepository.save(tx);

        // bank fee
        BigDecimal commissionAmount = tx.getAmount()
                .multiply(new BigDecimal("1.4"))
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        BankWebhookDto webhook = new BankWebhookDto(tx.getUuid(), status, tx.getAmount(), commissionAmount, description);

        try {
            String json = new ObjectMapper().writeValueAsString(webhook);
            String signature = hmacSigner.sign(json, bankSecretKey);

            restClient.post()
                    .uri(tx.getCallbackUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Bank-Signature", signature)
                    .body(json)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Вебхук банка по {} ({}) отправлен в шлюз", tx.getUuid(), status);
        } catch (Exception e) {
            log.error("Ошибка отправки вебхука банка по {}", tx.getUuid(), e);
        }
    }

}
