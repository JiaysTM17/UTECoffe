package com.utecoffe.repository;

import com.utecoffe.entity.Order;
import com.utecoffe.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderCode(String orderCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Order> findWithLockById(Long id);

    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Order> findByUserIdInAndStatus(List<Long> userIds, OrderStatus status);

    // KDS Barista active queue for a store or all stores
    List<Order> findByStoreIdAndStatusInOrderByCreatedAtAsc(Long storeId, List<OrderStatus> statuses);

    List<Order> findByStatusInOrderByCreatedAtAsc(List<OrderStatus> statuses);

    long countByStoreIdAndStatusIn(Long storeId, List<OrderStatus> statuses);

    @Query("SELECT o FROM Order o WHERE o.store.id = :storeId ORDER BY o.createdAt DESC")
    List<Order> findRecentOrdersByStore(@Param("storeId") Long storeId);

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.store ORDER BY o.id DESC")
    List<Order> findRecentOrdersWithStore(org.springframework.data.domain.Pageable pageable);

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.store LEFT JOIN FETCH o.user ORDER BY o.id DESC")
    List<Order> findRecentForExportWithStoreAndUser(org.springframework.data.domain.Pageable pageable);

    @Query("SELECT o FROM Order o WHERE o.status = :status AND o.createdAt < :cutoff")
    List<Order> findStalePendingOrders(@Param("status") OrderStatus status, @Param("cutoff") LocalDateTime cutoff);

    boolean existsByUserIdAndStatusNotAndSubtotalGreaterThan(Long userId, OrderStatus status, java.math.BigDecimal subtotal);

    @Query("SELECT o FROM Order o WHERE o.store.id = :storeId AND o.status <> com.utecoffe.enums.OrderStatus.CANCELLED")
    List<Order> findNonCancelledByStoreId(@Param("storeId") Long storeId);

    long countByStoreIdAndStatusNot(Long storeId, OrderStatus status);

    long countByStatusNot(OrderStatus status);
}
