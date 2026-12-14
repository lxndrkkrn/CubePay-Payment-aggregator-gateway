package org.example.merchant.dtos.request;

public record SubmitCardPaymentDto(
        String cardNumber,
        String expiryMonth,
        String expiryYear,
        String cvv,
        String cardHolder
) {
}
