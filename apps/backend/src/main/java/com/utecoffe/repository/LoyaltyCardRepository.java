package com.utecoffe.repository;

import com.utecoffe.entity.LoyaltyCard;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface LoyaltyCardRepository extends JpaRepository<LoyaltyCard, Long> {
    Optional<LoyaltyCard> findByUserId(Long userId);
    List<LoyaltyCard> findByUserIdIn(Collection<Long> userIds);
    Optional<LoyaltyCard> findByCardNumber(String cardNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT lc FROM LoyaltyCard lc WHERE lc.user.id = :userId")
    Optional<LoyaltyCard> findWithLockByUserId(@Param("userId") Long userId);
}
