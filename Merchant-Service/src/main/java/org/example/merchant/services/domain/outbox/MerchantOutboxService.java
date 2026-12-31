package org.example.merchant.services.domain.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.merchant.entities.outbox.MerchantOutbox;
import org.example.merchant.repositories.outbox.MerchantOutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor

public class MerchantOutboxService {

    private final MerchantOutboxRepository merchantOutboxRepository;

    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void saveToOutbox(String eventType, Object payload) {
        try {
            MerchantOutbox outbox = new MerchantOutbox();

            outbox.setEventType(eventType);
            outbox.setPayload(objectMapper.writeValueAsString(payload));

            merchantOutboxRepository.save(outbox);
            log.info("Событие {} поставленно в очередь Outbox", outbox.getId());

        } catch (Exception e) {
            log.error("Критическая ошибка при сохранении события {} в Outbox", eventType, e);
            throw new RuntimeException("Не удалось сохранить событие в Outbox", e);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void saveAllToOutbox(List<MerchantOutbox> outbox) {
        try {
            merchantOutboxRepository.saveAll(outbox);
        } catch (Exception e) {
            log.error("Критическая ошибка при сохранении записей {} в Outbox", outbox, e);
            throw new RuntimeException("Не удалось сохранить записи в Outbox", e);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public int deleteOldProcessedEvents(LocalDateTime time) {
        try {
            return merchantOutboxRepository.deleteOldProcessedEvents(time);
        } catch (Exception e) {
            log.error("Критическая ошибка при удалении записей {} в Outbox", time, e);
            throw new RuntimeException("Не удалось удалить записи в Outbox", e);
        }
    }

}
