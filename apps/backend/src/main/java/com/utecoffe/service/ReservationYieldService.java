package com.utecoffe.service;

import com.utecoffe.dto.response.ReservationYieldPlanDto;

import java.time.LocalDateTime;

public interface ReservationYieldService {
    ReservationYieldPlanDto optimizeReservationSlots(Long storeId, int guestCount, LocalDateTime desiredTime, Long userId);
}
