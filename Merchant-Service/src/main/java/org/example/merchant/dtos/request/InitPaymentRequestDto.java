package org.example.merchant.dtos.request;

import java.math.BigDecimal;

public record InitPaymentRequestDto(
        String clientTransactionUuid,

        BigDecimal amount,
        String currency,

        String clientId,
        String clientIp,

        String callbackUrl,
        String redirectUrl
) {
}
