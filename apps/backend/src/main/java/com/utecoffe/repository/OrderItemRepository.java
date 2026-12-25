package com.utecoffe.repository;

import com.utecoffe.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderId(Long orderId);
    List<OrderItem> findByOrderIdIn(Collection<Long> orderIds);

    @Query("SELECT oi FROM OrderItem oi LEFT JOIN FETCH oi.product WHERE oi.order.store.id = :storeId AND oi.order.status <> com.utecoffe.enums.OrderStatus.CANCELLED")
    List<OrderItem> findNonCancelledByStoreId(@Param("storeId") Long storeId);

    @Query("SELECT oi FROM OrderItem oi LEFT JOIN FETCH oi.product LEFT JOIN FETCH oi.order WHERE oi.order.status <> com.utecoffe.enums.OrderStatus.CANCELLED ORDER BY oi.id DESC")
    List<OrderItem> findRecentNonCancelledWithProduct(org.springframework.data.domain.Pageable pageable);
}
