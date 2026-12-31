package org.example.bank.dto.response;

public record SubmitPaymentResponseDto(
        String acsUrl,
        String bankTransactionUuid
) {
}
