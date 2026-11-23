package org.example.merchant.dtos.response;

public record CreateStoreResponseDto(
        String storeUuid,
        String storeName,
        String publicApiKey,
        String secretApiKey
) {
}
