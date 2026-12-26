package com.utecoffe.repository;

import com.utecoffe.entity.OrderItemTopping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderItemToppingRepository extends JpaRepository<OrderItemTopping, Long> {
    List<OrderItemTopping> findByOrderItemId(Long orderItemId);

    @Query("SELECT oit FROM OrderItemTopping oit LEFT JOIN FETCH oit.topping WHERE oit.orderItem.id IN :itemIds")
    List<OrderItemTopping> findByOrderItemIdInWithTopping(@Param("itemIds") List<Long> itemIds);
}
