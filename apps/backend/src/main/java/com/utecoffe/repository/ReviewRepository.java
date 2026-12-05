package com.utecoffe.repository;

import com.utecoffe.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    @Query("SELECT r FROM Review r LEFT JOIN FETCH r.user WHERE r.product.id = :productId AND r.isApproved = true ORDER BY r.createdAt DESC")
    List<Review> findByProductIdAndIsApprovedTrueOrderByCreatedAtDesc(@Param("productId") Long productId);

    List<Review> findByUserId(Long userId);

    boolean existsByUserIdAndProductIdAndOrderId(Long userId, Long productId, Long orderId);

    boolean existsByUserIdAndProductIdAndOrderIsNull(Long userId, Long productId);

    List<Review> findTop30ByIsApprovedTrueOrderByCreatedAtDesc();
}
