package com.utecoffe.service;

import com.utecoffe.dto.response.BalancedShiftCoverDto;

public interface WeightedShiftSetCoverService {
    BalancedShiftCoverDto solveOptimalShiftCover(Long storeId);
}
