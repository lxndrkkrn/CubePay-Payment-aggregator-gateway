package org.example.merchant.dtos.request;

import java.math.BigDecimal;

public record BankWebhookDto(
        String bankTransactionUuid,
        String status,
        BigDecimal amount,
        BigDecimal commissionBank,
        String description
) {
}
