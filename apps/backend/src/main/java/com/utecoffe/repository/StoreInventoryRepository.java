package com.utecoffe.repository;

import com.utecoffe.entity.StoreInventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StoreInventoryRepository extends JpaRepository<StoreInventory, Long> {
    List<StoreInventory> findByStoreId(Long storeId);
    Optional<StoreInventory> findByStoreIdAndIngredientId(Long storeId, Long ingredientId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT si FROM StoreInventory si WHERE si.id = :id")
    Optional<StoreInventory> findWithLockById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT si FROM StoreInventory si WHERE si.store.id = :storeId AND si.ingredient.id = :ingredientId")
    Optional<StoreInventory> findWithLockByStoreIdAndIngredientId(@Param("storeId") Long storeId, @Param("ingredientId") Long ingredientId);

    @Query("SELECT si FROM StoreInventory si WHERE si.store.id = :storeId AND si.currentStock <= si.safetyStock")
    List<StoreInventory> findLowStockAlerts(@Param("storeId") Long storeId);

    @Query("SELECT si FROM StoreInventory si LEFT JOIN FETCH si.ingredient LEFT JOIN FETCH si.store")
    List<StoreInventory> findAllWithStoreAndIngredient();
}
