package org.example.merchant.dtos.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CheckoutSessionResponseDto(
        String transactionUuid,
        String storeName,
        BigDecimal amount,
        String currency,
        String status,
        LocalDateTime expireAt
) {
}
