package org.example.merchant.repositories.outbox;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.example.merchant.entities.outbox.MerchantOutbox;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MerchantOutboxRepository extends JpaRepository<MerchantOutbox, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({
            @QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2")
    })
    @Query("SELECT o FROM MerchantOutbox o WHERE o.status = :status ORDER BY o.createdAt ASC")
    List<MerchantOutbox> findNewEventsBatchForUpdate(Pageable pageable, @Param("status") String status);

    @Modifying
    @Query("DELETE FROM MerchantOutbox o WHERE o.status = 'PROCESSED' AND o.createdAt < :threshold")
    int deleteOldProcessedEvents(@Param("threshold") LocalDateTime threshold);

}
