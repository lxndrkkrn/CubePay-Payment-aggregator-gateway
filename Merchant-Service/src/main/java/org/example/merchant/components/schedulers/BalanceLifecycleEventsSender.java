package org.example.merchant.components.schedulers;

import dto.balance.CreateStoreBalanceDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.merchant.entities.Store;
import org.example.merchant.entities.outbox.MerchantOutbox;
import org.example.merchant.services.domain.outbox.FindMerchantOutboxService;
import org.example.merchant.services.domain.outbox.MerchantOutboxService;
import org.example.merchant.services.domain.store.FindStoreService;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
@RequiredArgsConstructor

public class BalanceLifecycleEventsSender {

    private final FindMerchantOutboxService findMerchantOutboxService;
    private final MerchantOutboxService merchantOutboxService;

    private final KafkaTemplate<String, String> stringKafkaTemplate;

    private final Map<String, String> EVENT_MAP = Map.of(
            "CREATE_STORE", "create-store-balance-topic",
            "PROCESS_PAYMENT_SUCCESS", "process-payment-success-topic", // <-- Сюда уже подписан твой Balance-Service!
            "MERCHANT_WEBHOOK_NOTIFY", "merchant-webhook-topic"
    );

    @Scheduled(fixedDelay = 500)
    @Transactional
    public void mainSendHandler() {
        List<MerchantOutbox> outboxes = findMerchantOutboxService.findNewEventsBatchForUpdate(PageRequest.of(0, 50), "NEW");

        if (outboxes == null || outboxes.isEmpty()) {
            return;
        }

        for (MerchantOutbox outbox : outboxes) {

            String topic = EVENT_MAP.get(outbox.getEventType());

            if (topic == null) {
                log.error("Неизвестный тип события Outbox ID {}: {}", outbox.getId(), outbox.getEventType());
                outbox.setStatus("FAILED");
                continue;
            }

            try {
                stringKafkaTemplate.send(topic, outbox.getIdempotentKey(), outbox.getPayload()).get(5, TimeUnit.SECONDS);

                outbox.setStatus("PROCESSED");

            } catch (Exception e) {
                log.error("Ошибка отправки Outbox ID {} в топик {}. Повторим на следующем тике.", outbox.getId(), "'create-store-balance-topic'", e);
            }

            merchantOutboxService.saveAllToOutbox(outboxes);
        }
    }

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void removeOldProcessedEvents() {
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
        int deletedCount = merchantOutboxService.deleteOldProcessedEvents(sevenDaysAgo);

        if (deletedCount > 0) {
            log.info("Очистка Outbox: удалено {} старых обработанных записей", deletedCount);
        }
    }
}
