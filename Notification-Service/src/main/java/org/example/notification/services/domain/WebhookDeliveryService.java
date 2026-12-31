package org.example.notification.services.domain;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exceptions.domain.client.NotFound;
import org.example.notification.components.security.ApiKeyGenerator;
import org.example.notification.entities.WebhookDelivery;
import org.example.notification.repositories.WebhookDeliveryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor

public class WebhookDeliveryService {

    private final WebhookDeliveryRepository webhookDeliveryRepository;

    private final ApiKeyGenerator apiKeyGenerator;

    @Value("${webhook.max-attempts}")
    private long MAX_ATTEMPTS;

    @Value("${webhook.retry-delay-s}")
    private long RETRY_DELAY_S;

    private final ObjectMapper objectMapper;

    @Transactional
    public void createWebhook(String idempotencyKey, String eventType, Long storeId, String callbackUrl, Object payloadDto) {
        if (webhookDeliveryRepository.existsByIdempotencyKey(idempotencyKey)) {
            log.info("Вебхук с ключом {} уже запланирован. Пропускаем.", idempotencyKey);
            return;
        }
        try {
            WebhookDelivery delivery = new WebhookDelivery();

            delivery.setIdempotencyKey(idempotencyKey);
            delivery.setEventType(eventType);
            delivery.setStoreId(storeId);
            delivery.setCallbackWebhookUrl(callbackUrl);
            delivery.setPayload(objectMapper.writeValueAsString(payloadDto));
            delivery.setNextRetryAt(LocalDateTime.now());

            webhookDeliveryRepository.save(delivery);
            log.info("Запланирован вебхук {} для магазина {}", eventType, storeId);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка сериализации payload для вебхука", e);
        }
    }

    @Transactional
    public void changeWebhookDeliveryStatus(String uuid, String status) {
        log.info("Смена статуса на {} для вебхука {}", status, uuid);

        WebhookDelivery delivery = webhookDeliveryRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFound("Вебхук не найден"));

        delivery.setStatus(status);

        webhookDeliveryRepository.save(delivery);
        log.info("Статус у вебхука {} изменён на {}", uuid, status);
    }

    @Transactional
    public int deleteWebhookDeliveryByStatus(String status) {
        log.info("Удаление вебхуков со статусом {}", status);
        return webhookDeliveryRepository.deleteWebhookDeliveryByStatus(status);
    }

    @Transactional
    public WebhookDelivery newAttemptHandle(String uuid) {
        log.info("Используется newAttemptHandle для вебхука {}", uuid);

        WebhookDelivery delivery = webhookDeliveryRepository.findByUuidForUpdate(uuid)
                .orElseThrow(() -> new NotFound("Вебхук не найден"));

        int nextAttempt = delivery.getAttemptAmount() + 1;
        delivery.setAttemptAmount(nextAttempt);

        if (nextAttempt >= MAX_ATTEMPTS) {
            delivery.setStatus("FAILED");

            log.warn("Вебхук {} исчерпал лимит попыток ({}) и переведен в FAILED", uuid, MAX_ATTEMPTS);
        } else {
            long delaySeconds = 1L << Math.min(nextAttempt, 12);
            LocalDateTime newNextRetryAt = LocalDateTime.now().plusSeconds(delaySeconds);

            delivery.setNextRetryAt(newNextRetryAt);

            log.info("Вебхук {} отложен до {}; следующая попытка: {}", uuid, newNextRetryAt, nextAttempt);
        }

        return webhookDeliveryRepository.save(delivery);
    }

}
