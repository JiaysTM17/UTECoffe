package com.utecoffe.service.impl;

import com.utecoffe.dto.response.CouponKnapsackResultDto;
import com.utecoffe.entity.Coupon;
import com.utecoffe.entity.LoyaltyCard;
import com.utecoffe.enums.DiscountType;
import com.utecoffe.enums.LoyaltyTier;
import com.utecoffe.repository.CouponRepository;
import com.utecoffe.repository.LoyaltyCardRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CouponOptimizationServiceImplTest {

    @Mock
    private CouponRepository couponRepository;
    @Mock
    private LoyaltyCardRepository loyaltyCardRepository;

    @InjectMocks
    private CouponOptimizationServiceImpl service;

    @Test
    void findOptimalCouponCombinationForUser_shouldCapFreeshipAtShippingFeeAndBatchLoadCoupons() {
        ReflectionTestUtils.setField(service, "loyaltyCardRepository", loyaltyCardRepository);

        Coupon freeship = Coupon.builder()
                .id(1L).code("FREESHIP30K").title("Free ship 30k")
                .discountType(DiscountType.FIXED_AMOUNT).discountValue(new BigDecimal("30000"))
                .minOrderValue(BigDecimal.ZERO).isActive(true)
                .startDate(LocalDateTime.now().minusDays(1)).endDate(LocalDateTime.now().plusDays(1))
                .build();
        Coupon gold = Coupon.builder()
                .id(2L).code("GOLD15K").title("Gold 15k")
                .discountType(DiscountType.FIXED_AMOUNT).discountValue(new BigDecimal("15000"))
                .minOrderValue(BigDecimal.ZERO).isActive(true)
                .startDate(LocalDateTime.now().minusDays(1)).endDate(LocalDateTime.now().plusDays(1))
                .build();
        Coupon vip = Coupon.builder()
                .id(3L).code("VIP_10K").title("VIP 10k")
                .discountType(DiscountType.FIXED_AMOUNT).discountValue(new BigDecimal("10000"))
                .minOrderValue(BigDecimal.ZERO).isActive(true)
                .startDate(LocalDateTime.now().minusDays(1)).endDate(LocalDateTime.now().plusDays(1))
                .build();

        when(loyaltyCardRepository.findByUserId(1L))
                .thenReturn(Optional.of(LoyaltyCard.builder().tier(LoyaltyTier.GOLD).build()));
        when(couponRepository.findByCodeIn(Set.of("FREESHIP30K", "GOLD15K", "VIP_10K")))
                .thenReturn(List.of(freeship, gold, vip));

        // Shipping fee = 15,000 -> FREESHIP30K must cap at 15,000, not 30,000!
        CouponKnapsackResultDto withShipping = service.findOptimalCouponCombinationForUser(
                new BigDecimal("100000"), new BigDecimal("15000"),
                List.of("FREESHIP30K", "GOLD15K", "VIP_10K"), 1L);

        assertEquals(new BigDecimal("30000"), withShipping.getMaxDiscountAmount());
        verify(couponRepository, never()).findByCode(anyString());
        verify(loyaltyCardRepository, times(1)).findByUserId(1L);

        // Shipping fee = 0 -> FREESHIP30K must NOT apply
        CouponKnapsackResultDto noShipping = service.findOptimalCouponCombinationForUser(
                new BigDecimal("100000"), BigDecimal.ZERO,
                List.of("FREESHIP30K", "GOLD15K", "VIP_10K"), 1L);

        assertEquals(new BigDecimal("15000"), noShipping.getMaxDiscountAmount());
        assertEquals(List.of("GOLD15K"), noShipping.getOptimalCouponCodes());
    }
}
