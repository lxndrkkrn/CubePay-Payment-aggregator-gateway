package org.example.merchant.components.schedulers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.merchant.entities.Transaction;
import org.example.merchant.services.domain.transaction.FindTransactionService;
import org.example.merchant.services.domain.transaction.TransactionService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor

public class TransactionExpirationScheduler {

    private final TransactionService transactionService;
    private final FindTransactionService findTransactionService;

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void transactionExpirationHandle() {
        int outdatedTransactions = transactionService.expireOutdatedTransactions(LocalDateTime.now());

        if (outdatedTransactions > 0) {
            log.info("Переведено в статус EXPIRED просроченных транзакций: {}", outdatedTransactions);
        }
    }
}
