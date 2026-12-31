package org.example.notification.dtos.response;

public record ResponseWebhookDeliveryDto(
        String webhookUuid,
        String status,
        String eventType,
        String payload
) {
}
