package org.example.merchant.dtos.request;

import java.math.BigDecimal;

public record BankPaymentRequestDto(
        String cardNumber,
        String expiryMonth,
        String expiryYear,
        String cvv,
        String cardHolder,

        BigDecimal amount,
        String currency,

        String bankResponseUrl
) {
}
