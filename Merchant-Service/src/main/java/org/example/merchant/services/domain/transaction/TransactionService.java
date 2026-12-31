package org.example.merchant.services.domain.transaction;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exceptions.domain.client.NotFound;
import org.example.merchant.entities.Store;
import org.example.merchant.entities.Transaction;
import org.example.merchant.repositories.TransactionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor

public class TransactionService {

    @Value("${app.commission-percent:3.00}")
    private BigDecimal commissionPercent;

    private final TransactionRepository transactionRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public Transaction createTransaction(
            String clientTransactionUuid,
            Store store,
            BigDecimal amount,
            BigDecimal commissionAmount,
            String currency,
            String clientId,
            String clientIp,
            LocalDateTime expiresAt,
            String callbackUrl,
            String redirectUrl
    ) {
        log.info("Создание новой транзакции: clientTransactionUuid: {}, clientId: {}, clientIp: {}, {} {}, StoreId: {}. {} (Живёт до {})", clientTransactionUuid, clientId, clientIp, amount, currency, store.getId(), LocalDateTime.now(), expiresAt);

        Transaction transaction = new Transaction();

        transaction.setClientTransactionUuid(clientTransactionUuid);
        transaction.setStore(store);
        transaction.setAmount(amount);
        transaction.setCommissionAmount(commissionAmount);
        transaction.setCurrency(currency);
        transaction.setClientId(clientId);
        transaction.setClientIp(clientIp);
        transaction.setExpiresAt(expiresAt);
        transaction.setCallbackUrl(callbackUrl);
        transaction.setRedirectUrl(redirectUrl);

        transaction.setCommissionPercent(commissionPercent);

        transactionRepository.save(transaction);

        log.info("Транзакция {} ({}) создана в {}", transaction.getUuid(), transaction.getId(), transaction.getCreatedAt());
        return transaction;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void changeTransactionStatus(String uuid, String status) {
        log.info("Смена статуса на {} для транзакции {}", status, uuid);

        Transaction transaction = transactionRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFound("Транзакция не найденна"));

        transaction.setStatus(status);

        transactionRepository.save(transaction);

        log.info("Транзакция {} поменяла статус на {}", uuid, status);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void changeTransactionBankFee(String uuid, BigDecimal fee) {
        log.info("Смена комиссии банка на {} для транзакции {}", fee, uuid);

        Transaction transaction = transactionRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFound("Транзакция не найденна"));

        transaction.setCommissionBank(fee);

        transactionRepository.save(transaction);

        log.info("Транзакция {} поменяла коммиссию банка на {}", uuid, fee);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void changeBankTransactionUuid(String uuid, String bankUuid) {
        log.info("Смена UUID банковской транзакции на {} для транзакции {}", bankUuid, uuid);

        Transaction transaction = transactionRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFound("Транзакция не найденна"));

        transaction.setBankTransactionUuid(bankUuid);
        transaction.setEndedAt(LocalDateTime.now());

        transactionRepository.save(transaction);

        log.info("Транзакция {} поменяла UUID транзакции банка на {}", uuid, bankUuid);
    }

    @Transactional(propagation = Propagation.MANDATORY, readOnly = false)
    public int expireOutdatedTransactions(LocalDateTime now) {
        return transactionRepository.expireOutdatedTransactions(now);
    }

}
