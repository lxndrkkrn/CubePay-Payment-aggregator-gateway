package org.example.merchant.services.application.paymentcycle;

import dto.paymentProcess.MerchantWebhookOutboxDto;
import dto.paymentProcess.ProcessPaymentSuccessDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exceptions.domain.client.BadRequest;
import org.example.exceptions.domain.client.TooManyRequests;
import org.example.exceptions.domain.server.ServiceUnavailable;
import org.example.merchant.dtos.request.BankPaymentRequestDto;
import org.example.merchant.dtos.request.BankWebhookDto;
import org.example.merchant.dtos.request.InitPaymentRequestDto;
import org.example.merchant.dtos.request.SubmitCardPaymentDto;
import org.example.merchant.dtos.response.CheckoutSessionResponseDto;
import org.example.merchant.dtos.response.InitPaymentResponseDto;
import org.example.merchant.dtos.response.SubmitPaymentResponseDto;
import org.example.merchant.entities.Store;
import org.example.merchant.entities.Transaction;
import org.example.merchant.services.domain.outbox.MerchantOutboxService;
import org.example.merchant.services.domain.store.FindStoreService;
import org.example.merchant.services.domain.store.StoreService;
import org.example.merchant.services.domain.transaction.FindTransactionService;
import org.example.merchant.services.domain.transaction.TransactionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor

public class PaymentProcessingAppService {

    @Value("${app.commission-percent:3.00}")
    private BigDecimal commissionPercent;

    @Value("${app.checkout-base-url:http://localhost:3000/pay}")
    private String checkoutBaseUrl;

    private final StoreService storeService;
    private final FindStoreService findStoreService;

    private final TransactionService transactionService;
    private final FindTransactionService findTransactionService;

    private final RestClient bankRestClient;

    private final MerchantOutboxService merchantOutboxService;

    @Transactional
    public InitPaymentResponseDto initPayment(InitPaymentRequestDto dto, String publicKey) {
        log.info("Иницилизируетсчя платёж...");

        if (
                dto.clientTransactionUuid().isEmpty() ||
                dto.amount().compareTo(BigDecimal.ZERO) <= 0 ||
                dto.currency().isEmpty() ||
                dto.clientId().isEmpty() ||
                dto.clientIp().isEmpty() ||
                dto.callbackUrl().isEmpty() ||
                dto.redirectUrl().isEmpty()
        ) {
            log.warn("Пришёл невалидный запрос на иницилизацию платежа");
            throw new BadRequest("Невалидные данные для иницилизации платежа");
        }

        Store store = findStoreService.findByPublicApiKey(publicKey);

        if (!"ACTIVE".equals(store.getStatus())) {
            throw new ServiceUnavailable("Магазин неактивен");
        }

        long transactionsPerMinute = findTransactionService.countRecentTransactionsByClientIdAndIp("CREATED", dto.clientId(), dto.clientIp(), 1);

        if (store.getTransactionsPerMinuteLimit().longValue() < transactionsPerMinute) {
            throw new TooManyRequests("Слишком много транзакций создано для этого магазина за последнее время");
        }

        if (findTransactionService.existByStoreIdAndClientTransactionUuid(store, dto.clientTransactionUuid())) {
            throw new BadRequest("Такая транзакция уже созданна");
        }

        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(10);

        // gateway fee
        BigDecimal commissionAmount = dto.amount()
                .multiply(commissionPercent)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);

        Transaction transaction = transactionService.createTransaction(
                dto.clientTransactionUuid(),
                store,
                dto.amount(),
                commissionAmount,
                dto.currency(),
                dto.clientId(),
                dto.clientIp(),
                expiresAt,
                dto.callbackUrl(),
                dto.redirectUrl()
        );

        String checkoutUrl = checkoutBaseUrl + "/" + transaction.getUuid();

        return new InitPaymentResponseDto(
                transaction.getUuid(),
                checkoutUrl,
                transaction.getExpiresAt()
        );
    }

    @Transactional
    public CheckoutSessionResponseDto getCheckoutSession(String transactionUuid) {
        log.info("Отдаём информацию о платеже...");

        Transaction transaction = findTransactionService.findByUuid(transactionUuid);

        if (!"CREATED".equals(transaction.getStatus())) {
            throw new BadRequest("Статус транзакции не позволяет что-то с ней сделать");
        }

        if (LocalDateTime.now().isAfter(transaction.getExpiresAt())) {
            throw new BadRequest("Срок действия транзакции истёк");
        }

        return new CheckoutSessionResponseDto(
                transactionUuid,
                transaction.getStore().getName(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getStatus(),
                transaction.getExpiresAt()
        );
    }

    @Transactional
    public SubmitPaymentResponseDto submitPaymentToBank(SubmitCardPaymentDto dto, String transactionUuid) {
        log.info("Пришли реквезиты на оплату транзакции {}", transactionUuid);

        Transaction transaction = findTransactionService.findByUuid(transactionUuid);

        if (!"CREATED".equals(transaction.getStatus())) {
            throw new BadRequest("Статус транзакции не позволяет что-то с ней сделать");
        }

        if (LocalDateTime.now().isAfter(transaction.getExpiresAt())) {
            throw new BadRequest("Срок действия транзакции истёк");
        }

        BankPaymentRequestDto requestDto = new BankPaymentRequestDto(
                dto.cardNumber(),
                dto.expiryMonth(),
                dto.expiryYear(),
                dto.cvv(),
                dto.cardHolder(),

                transaction.getAmount(),
                transaction.getCurrency(),

                "http://merchant-service:8081/api/v1/merchant/pay/webhook/bank"
        );

        SubmitPaymentResponseDto bankResponse = bankRestClient.post()
                .uri("/api/v1/acquiring/pay")
                .body(requestDto)
                .retrieve()
                .body(SubmitPaymentResponseDto.class);

        if (bankResponse == null || bankResponse.bankTransactionUuid() == null) {
            throw new ServiceUnavailable("Банк-эквайер временно недоступен");
        }

        transactionService.changeBankTransactionUuid(transactionUuid, bankResponse.bankTransactionUuid());
        transactionService.changeTransactionStatus(transactionUuid, "PROCESSING");

        return bankResponse;
    }

    @Transactional
    public void handleBankWebhook(BankWebhookDto webhook) {
        log.info("Получен вебхук от банка по операции {}: статус={}",
                webhook.bankTransactionUuid(), webhook.status());

        Transaction transaction = findTransactionService.findByBankTransactionUuidForUpdate(webhook.bankTransactionUuid());

        if ("SUCCESS".equals(transaction.getStatus()) || "FAILED".equals(transaction.getStatus())) {
            log.info("Транзакция {} уже в финальном статусе {}. Игнорируем дубль вебхука.",
                    transaction.getUuid(), transaction.getStatus());
            return;
        }

        if (!"SUCCESS".equalsIgnoreCase(webhook.status())) {
            transactionService.changeTransactionStatus(transaction.getUuid(), "FAILED");

            MerchantWebhookOutboxDto failedEvent = new MerchantWebhookOutboxDto(
                    transaction.getUuid(),
                    transaction.getClientTransactionUuid(),
                    transaction.getStore().getId(),
                    transaction.getCallbackUrl(),
                    "FAILED",
                    transaction.getAmount(),
                    transaction.getCurrency()
            );

            merchantOutboxService.saveToOutbox("MERCHANT_WEBHOOK_NOTIFY", failedEvent);

            return;
        }

        if (webhook.amount() == null || webhook.amount().compareTo(transaction.getAmount()) != 0) {
            log.error("Сумма транзакции агрегатора не совпадает с суммой транзакции банка");
            throw new BadRequest("Сумма транзакции агрегатора не совпадает с суммой транзакции банка");
        }

        transactionService.changeTransactionStatus(transaction.getUuid(), "SUCCESS");
        transactionService.changeTransactionBankFee(transaction.getUuid(), webhook.commissionBank());

        BigDecimal storeAmount = transaction.getAmount().subtract(transaction.getCommissionAmount());

        ProcessPaymentSuccessDto balanceSuccessEvent = new ProcessPaymentSuccessDto(
                transaction.getUuid(),
                transaction.getStore().getId(),
                transaction.getAmount(),
                storeAmount,
                transaction.getCommissionAmount(),
                webhook.commissionBank(),
                false,
                Instant.now()
        );

        merchantOutboxService.saveToOutbox("PROCESS_PAYMENT_SUCCESS", balanceSuccessEvent);

        MerchantWebhookOutboxDto successEvent = new MerchantWebhookOutboxDto(
                transaction.getUuid(),
                transaction.getClientTransactionUuid(),
                transaction.getStore().getId(),
                transaction.getCallbackUrl(),
                "SUCCESS",
                transaction.getAmount(),
                transaction.getCurrency()
        );

        merchantOutboxService.saveToOutbox("MERCHANT_WEBHOOK_NOTIFY", successEvent);

        log.info("Платеж {} успешно завершен. События поставлены в Очередь.", transaction.getUuid());
    }

}
