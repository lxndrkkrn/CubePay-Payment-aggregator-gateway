package dto.paymentProcess;

import java.math.BigDecimal;

public record MerchantWebhookOutboxDto(
        String transactionUuid,
        String clientTransactionUuid,
        Long storeId,
        String callbackUrl,
        String status,
        BigDecimal amount,
        String currency
) {
}
