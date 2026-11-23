package org.example.merchant.components.store;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import dto.balance.CreateStoreBalanceOutboxDto;
import org.example.exceptions.domain.client.BadRequest;
import org.example.exceptions.domain.client.NotFound;
import org.example.merchant.services.application.store.StoreLifecycleAppService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor

public class StoreLifecycleListener {

    private final StoreLifecycleAppService storeLifecycleAppService;

    @KafkaListener(topics = "store-balance-created-topic", groupId = "merchant-service")
    public void onBalanceCreatedHandle(CreateStoreBalanceOutboxDto event) {
        try {
            log.info("Получен ответ от Balance-Service: balanceId={}, storeId={}",
                    event != null ? event.balanceId() : null,
                    event != null ? event.storeId() : null);

            storeLifecycleAppService.activateStoreWithBalance(event);

        } catch (DataIntegrityViolationException e) {
            log.warn("Дубликат события привязки баланса. Игнорируем.");
        } catch (BadRequest | NotFound e) {
            log.error("Ошибка привязки баланса к магазину: {}. Отброшено.", e.getMessage());
        } catch (Exception e) {
            log.error("Временная ошибка при активации магазина. Будет выполнен повтор.", e);
            throw e;
        }
    }
}
