package org.example.merchant.dtos.response;

import java.time.LocalDateTime;

public record InitPaymentResponseDto(
        String transactionUuid,
        String checkoutUrl,
        LocalDateTime expiresAt
) {
}
