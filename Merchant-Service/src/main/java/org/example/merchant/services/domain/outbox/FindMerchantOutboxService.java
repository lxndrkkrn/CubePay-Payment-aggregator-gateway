package org.example.merchant.services.domain.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exceptions.domain.client.NotFound;
import org.example.merchant.entities.outbox.MerchantOutbox;
import org.example.merchant.repositories.outbox.MerchantOutboxRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor

public class FindMerchantOutboxService {

    private final MerchantOutboxRepository merchantOutboxRepository;

    @Transactional(propagation = Propagation.MANDATORY, readOnly = true)
    public MerchantOutbox findById(Long id) {
        return merchantOutboxRepository.findById(id)
                .orElseThrow(() -> new NotFound("Запись не найдена"));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public List<MerchantOutbox> findNewEventsBatchForUpdate(Pageable pageable, String status) {
        return merchantOutboxRepository.findNewEventsBatchForUpdate(pageable, status);
    }
}
