package com.utecoffe.service;

import com.utecoffe.dto.response.RoastCurvePidProfileDto;

public interface RoastCurvePidControlService {
    RoastCurvePidProfileDto simulatePidRoastProfile(String originLot, int targetDurationMin);
}
