package org.example.notification.components.schedulers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.notification.services.domain.FindWebhookDeliveryService;
import org.example.notification.services.domain.WebhookDeliveryService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@RequiredArgsConstructor

public class GarbageCollectorScheduler {

    private final WebhookDeliveryService webhookDeliveryService;
    private final FindWebhookDeliveryService findWebhookDeliveryService;

    @Scheduled(cron = "0 0 4 * * *")
    @Transactional
    public void garbageCollectorHandle() {
        int deletedCount = webhookDeliveryService.deleteWebhookDeliveryByStatus("DELIVERED");
        log.info("Удалено из базы {} доставленных вебхуков", deletedCount);
    }

}
