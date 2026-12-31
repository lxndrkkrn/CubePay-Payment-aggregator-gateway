package org.example.notification.dtos.request;

public record RequestWebhookDeliveryDto(
        String webhookUuid,
        String status,
        String eventType,
        String payload
) {
}
