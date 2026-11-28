package com.utecoffe.repository;

import com.utecoffe.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RefundRepository extends JpaRepository<Refund, Long> {
    Optional<Refund> findByRefundCode(String refundCode);
    Optional<Refund> findByPaymentId(Long paymentId);
    boolean existsByPaymentId(Long paymentId);
}
