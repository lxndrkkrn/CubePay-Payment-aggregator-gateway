package org.example.notification.components.listeners;

import dto.paymentProcess.MerchantWebhookOutboxDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exceptions.domain.client.BadRequest;
import org.example.exceptions.domain.client.NotFound;
import org.example.notification.services.domain.WebhookDeliveryService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

@Component
@Slf4j
@RequiredArgsConstructor

public class VerdictSettlementListener {

    private final WebhookDeliveryService webhookDeliveryService;

    @KafkaListener(topics = "merchant-webhook-topic", groupId = "notification-service")
    public void onPaymentWebhookEvent(MerchantWebhookOutboxDto event) {
        try {
            if (event == null || event.callbackUrl() == null || event.callbackUrl().isBlank() || event.status() == null || event.status().isBlank()) {
                log.error("Нету URL для ответного вебхука (payment) или сообщение пусто");
                return;
            }

            String eventType = "PAYMENT_" + event.status().toUpperCase();
            String idempotencyKey = "WEBHOOK_" + eventType + "_" + event.transactionUuid();

            webhookDeliveryService.createWebhook(idempotencyKey, eventType, event.storeId(), event.callbackUrl(), event);

        } catch (DataIntegrityViolationException e) {
            log.warn("Получен дубликат сообщения. Игнорируем");
        } catch (NotFound | BadRequest e) {
            log.error("Получено невалидное сообщение: {} (Отброшено)", e.getMessage());
        } catch (Exception e) {
            log.error("Временная ошибка при чтении сообщения. Будет выполнен повтор", e);
            throw e;
        }
    }

//    @KafkaListener(topics = "refund-webhook-topic", groupId = "notification-service")
//    public void onRefundWebhookEvent(MerchantWebhookOutboxDto event) {
//        try {
//            if (event == null || event.callbackUrl() == null || event.callbackUrl().isBlank()) {
//                log.error("Нету URL для ответного вебхука (refund) или сообщение пусто");
//                return;
//            }
//
//            String eventType = "REFUND" + event.status().toUpperCase();
//            String idempotencyKey = "WEBHOOK_" + eventType + "_" + event.transactionUuid();
//
//            webhookDeliveryService.scheduleWebhook(idempotencyKey, eventType, event.storeId(), event.callbackUrl(), event);
//
//        } catch (DataIntegrityViolationException e) {
//            log.warn("Получен дубликат сообщения. Игнорируем");
//        } catch (NotFound | BadRequest e) {
//            log.error("Получено невалидное сообщение: {} (Отброшено)", e.getMessage());
//        } catch (Exception e) {
//            log.error("Временная ошибка при чтении сообщения. Будет выполнен повтор", e);
//            throw e;
//        }
//    }

}
