package com.utecoffe.repository;

import com.utecoffe.entity.StoreTable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StoreTableRepository extends JpaRepository<StoreTable, Long> {
    List<StoreTable> findByStoreIdAndIsActiveTrue(Long storeId);
    Optional<StoreTable> findByStoreIdAndTableNumber(Long storeId, String tableNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM StoreTable t WHERE t.id = :id")
    Optional<StoreTable> findWithLockById(@Param("id") Long id);
}
