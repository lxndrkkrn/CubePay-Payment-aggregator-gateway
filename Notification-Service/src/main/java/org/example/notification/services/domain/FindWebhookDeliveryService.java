package org.example.notification.services.domain;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exceptions.domain.client.NotFound;
import org.example.notification.entities.WebhookDelivery;
import org.example.notification.repositories.WebhookDeliveryRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.awt.print.Pageable;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor

public class FindWebhookDeliveryService {

    private final WebhookDeliveryRepository webhookDeliveryRepository;

    @Transactional(propagation = Propagation.MANDATORY, readOnly = true)
    public WebhookDelivery findWebhookDeliveryByUuid(String uuid) {
        return webhookDeliveryRepository.findByUuid(uuid)
                .orElseThrow(() -> new NotFound("Вебхук не найден"));
    }

    @Transactional(propagation = Propagation.MANDATORY, readOnly = false)
    public WebhookDelivery findWebhookDeliveryByUuidForUpdate(String uuid) {
        return webhookDeliveryRepository.findByUuidForUpdate(uuid)
                .orElseThrow(() -> new NotFound("Вебхук не найден"));
    }

    @Transactional(propagation = Propagation.MANDATORY, readOnly = false)
    public List<WebhookDelivery> findWebhookDeliveryByNextRetryAt(PageRequest pageable, LocalDateTime now) {
        return webhookDeliveryRepository.findWebhookByNextRetryAt(pageable, now);
    }

    @Transactional(propagation = Propagation.MANDATORY, readOnly = true)
    public WebhookDelivery findWebhookDeliveryByIdempotencyKey(String idempotencyKey) {
        return webhookDeliveryRepository.findByIdempotencyKey(idempotencyKey)
                .orElseThrow(() -> new NotFound("Вебхук не найден"));
    }

    @Transactional(propagation = Propagation.MANDATORY, readOnly = true)
    public boolean existsWebhookDeliveryByIdempotencyKey(String idempotencyKey) {
        return webhookDeliveryRepository.existsByIdempotencyKey(idempotencyKey);
    }

}
