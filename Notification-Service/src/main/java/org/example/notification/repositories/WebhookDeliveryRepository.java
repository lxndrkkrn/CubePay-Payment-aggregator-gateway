package org.example.notification.repositories;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.example.notification.entities.WebhookDelivery;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.awt.print.Pageable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({
            @QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2")
    })
    @Query("SELECT w FROM WebhookDelivery w WHERE w.status = 'NEW' AND w.nextRetryAt <= :nextRetryAt ORDER BY w.nextRetryAt ASC")
    List<WebhookDelivery> findWebhookByNextRetryAt(PageRequest pageRequest, @Param("nextRetryAt") LocalDateTime nextRetryAt);

    @Modifying
    @Query("DELETE FROM WebhookDelivery w WHERE w.status = :status")
    int deleteWebhookDeliveryByStatus(@Param("status") String status);

    Optional<WebhookDelivery> findByUuid(String uuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM WebhookDelivery w WHERE w.uuid = :uuid")
    Optional<WebhookDelivery> findByUuidForUpdate(@Param("uuid") String uuid);

    Optional<WebhookDelivery> findByIdempotencyKey(String idempotencyKey);

    boolean existsByIdempotencyKey(String idempotencyKey);
}
