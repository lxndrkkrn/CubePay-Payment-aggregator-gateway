package dto.balance;

public record CreateStoreBalanceOutboxDto(
        Long balanceId,
        Long storeId
) {
}
