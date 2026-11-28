package com.utecoffe.service;

import com.utecoffe.dto.response.MenuDemandDriftDto;

public interface MenuDemandShiftService {
    MenuDemandDriftDto analyzeDemandShiftAndTrends(int limit);
}
