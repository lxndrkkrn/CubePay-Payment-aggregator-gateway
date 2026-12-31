package org.example.merchant.services.application.store;

import dto.balance.CreateStoreBalanceDto;
import dto.store.CreateStoreDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import dto.balance.CreateStoreBalanceOutboxDto;
import org.example.exceptions.domain.client.BadRequest;
import org.example.merchant.components.ApiKeyGenerator;
import org.example.merchant.dtos.response.CreateStoreResponseDto;
import org.example.merchant.entities.Store;
import org.example.merchant.services.domain.outbox.MerchantOutboxService;
import org.example.merchant.services.domain.store.FindStoreService;
import org.example.merchant.services.domain.store.StoreService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor

public class StoreLifecycleAppService {

    private final StoreService storeService;
    private final FindStoreService findStoreService;

    private final ApiKeyGenerator apiKeyGenerator;

    private final MerchantOutboxService merchantOutboxService;

    @Transactional
    public CreateStoreResponseDto createStore(CreateStoreDto dto) {
        log.info("Создание магазина");

        if (dto == null || dto.name() == null || dto.name().isBlank()) {
            throw new BadRequest("Название магазина не может быть пустым");
        }

        String publicApiKey = apiKeyGenerator.generatePublicKey();
        String secretApiKey = apiKeyGenerator.generateSecretKey();

        Store store = storeService.createStore(dto.name(), secretApiKey, publicApiKey);

        CreateStoreBalanceDto event = new CreateStoreBalanceDto(
                store.getId()
        );

        merchantOutboxService.saveToOutbox("CREATE_STORE", event);

        return new CreateStoreResponseDto(
                store.getUuid(),
                store.getName(),
                publicApiKey,
                secretApiKey
        );
    }

    @Transactional
    public void activateStoreWithBalance(CreateStoreBalanceOutboxDto event) {
        if (event == null || event.storeId() == null || event.balanceId() == null) {
            throw new BadRequest("Некорректные данные привязки баланса");
        }

        Store store = findStoreService.findById(event.storeId());

        if ("ACTIVE".equals(store.getStatus()) && store.getBalanceId() != null) {
            log.info("Магазин ID {} уже активирован с балансом ID {}", store.getId(), store.getBalanceId());
            return;
        }

        store.setBalanceId(event.balanceId());
        store.setStatus("ACTIVE");

        log.info("Магазин ID {} успешно привязан к балансу ID {} и переведен в статус ACTIVE",
                store.getId(), event.balanceId());
    }

    @Transactional(readOnly = true)
    public String getStoreSecretKey(Long storeId) {
        if (storeId == null || storeId <= 0) {
            throw new BadRequest("Некорректный ID магазина");
        }
        return findStoreService.findById(storeId).getSecretApiKey();
    }

}
