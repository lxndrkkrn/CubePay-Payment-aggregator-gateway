package org.example.merchant.dtos.response;

public record SubmitPaymentResponseDto(
        String acsUrl,
        String bankTransactionUuid
) {
}
