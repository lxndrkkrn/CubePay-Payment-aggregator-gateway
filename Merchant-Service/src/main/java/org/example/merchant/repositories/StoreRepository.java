package org.example.merchant.repositories;

import jakarta.persistence.LockModeType;
import org.example.merchant.entities.Store;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StoreRepository extends JpaRepository<Store, Long> {

    Optional<Store> findByUuid(String uuid);

    Optional<Store> findBySecretApiKey(String secretApiKey);

    Optional<Store> findByPublicApiKey(String publicApiKey);

    Optional<Store> findByBalanceId(Long balanceId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Store> findTop10ByStatus(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Store s WHERE s.id = :id")
    Optional<Store> findByIdForUpdate(@Param("id") Long id);

}
