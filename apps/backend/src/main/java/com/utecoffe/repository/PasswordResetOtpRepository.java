
package com.utecoffe.repository;

import com.utecoffe.entity.PasswordResetOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PasswordResetOtpRepository
        extends JpaRepository<PasswordResetOtp, Long> {

    Optional<PasswordResetOtp>
    findTopByUser_IdAndUsedFalseOrderByCreatedAtDesc(Long userId);

    List<PasswordResetOtp> findByUser_IdAndUsedFalse(Long userId);
}
