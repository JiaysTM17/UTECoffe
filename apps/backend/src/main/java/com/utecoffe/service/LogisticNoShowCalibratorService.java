package com.utecoffe.service;

import com.utecoffe.dto.response.IrlsNoShowCalibrationDto;

public interface LogisticNoShowCalibratorService {
    IrlsNoShowCalibrationDto calibrateReservationNoShowRisk(double l2Lambda);
}
