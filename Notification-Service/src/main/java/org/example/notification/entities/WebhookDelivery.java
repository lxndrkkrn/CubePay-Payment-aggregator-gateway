package org.example.notification.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import jakarta.persistence.Id;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "webhook_deliveries",
        indexes = {
            @Index(name = "idx_webhook_status_retry", columnList = "status, nextRetryAt")
        })
@ToString
@Getter
@Setter

public class WebhookDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String uuid;

    @NotBlank
    @Column(nullable = false, unique = true, updatable = false)
    private String idempotencyKey;

    @NotNull @NotBlank
    private String status = "NEW";

    @NotNull @NotBlank
    private String eventType;

    @NotNull @NotBlank
    private String payload;

    @NotNull
    private Long storeId;

    @NotNull
    private String callbackWebhookUrl;

    @NotNull
    private Integer attemptAmount = 0;

    @NotNull
    private LocalDateTime nextRetryAt = LocalDateTime.now();

    @PrePersist
    private void init() {
        if (this.uuid == null) {
            this.uuid = UUID.randomUUID().toString();
        }
    }
}
