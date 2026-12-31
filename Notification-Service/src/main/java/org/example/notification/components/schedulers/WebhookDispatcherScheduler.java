package org.example.notification.components.schedulers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exceptions.domain.server.ServiceUnavailable;
import org.example.notification.components.security.HmacSigner;
import org.example.notification.entities.WebhookDelivery;
import org.example.notification.services.domain.FindWebhookDeliveryService;
import org.example.notification.services.domain.WebhookDeliveryService;
import org.hibernate.query.Page;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.awt.print.Pageable;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor

public class WebhookDispatcherScheduler {

    private final FindWebhookDeliveryService findWebhookDeliveryService;
    private final WebhookDeliveryService webhookDeliveryService;

    private final HmacSigner hmacSigner;
    private final RestClient restClient;

    // test
    @Value("${webhook.get-secret-url:http://localhost:8081/api/v1/merchant/store/secret-key/}")
    private String getSecretUrl;

    @Value("${app.internal-secret}")
    private String internalSecret;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void webhookDispatcherHandle() {

        List<WebhookDelivery> deliveries = findWebhookDeliveryService.findWebhookDeliveryByNextRetryAt(
                PageRequest.of(0, 50),
                LocalDateTime.now()
        );

        for (WebhookDelivery webhook : deliveries) {
            sendSingleWebhook(webhook);
        }
    }

    private String getSecretKeyFromStore(Long storeId) {
        try {
            return restClient.get()
                    .uri(getSecretUrl + storeId)
                    .header("X-Internal-Secret", internalSecret)
                    .retrieve()
                    .body(String.class);

        } catch (Exception e) {
            log.error("Не удалось получить secret api key магазина {}", storeId, e);
            throw new ServiceUnavailable("Не удалось получить secret api key магазина");
        }
    }

    private void sendSingleWebhook(WebhookDelivery webhook) {
        try {
            String timestamp = String.valueOf(Instant.now().getEpochSecond());
            String dataToSign = timestamp + "." + webhook.getPayload();
            String signature = hmacSigner.sign(dataToSign, getSecretKeyFromStore(webhook.getStoreId()));

            ResponseEntity<Void> response = restClient.post()
                    .uri(webhook.getCallbackWebhookUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Webhook-Id", webhook.getUuid())
                    .header("X-Webhook-Event", webhook.getEventType())
                    .header("X-Webhook-Timestamp", timestamp)
                    .header("X-Webhook-Signature", "v1=" + signature)
                    .body(webhook.getPayload())
                    .retrieve()
                    .toBodilessEntity();

            if (response.getStatusCode().is2xxSuccessful()) {
                webhookDeliveryService.changeWebhookDeliveryStatus(webhook.getUuid(), "DELIVERED");
                log.info("Вебхук {} успешно доставлен на {}", webhook.getUuid(), webhook.getCallbackWebhookUrl());
            } else {
                webhookDeliveryService.newAttemptHandle(webhook.getUuid());
            }
        } catch (Exception e) {
            log.warn("Не удалось доставить вебхук {} на {}: {}",
                    webhook.getUuid(), webhook.getCallbackWebhookUrl(), e.getMessage());
            webhookDeliveryService.newAttemptHandle(webhook.getUuid());
        }
    }
}
