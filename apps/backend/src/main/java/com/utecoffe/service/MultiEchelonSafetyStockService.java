package com.utecoffe.service;

import com.utecoffe.dto.response.MultiEchelonInventoryDto;

public interface MultiEchelonSafetyStockService {
    MultiEchelonInventoryDto optimizeClarkScarfEchelon(double targetServiceZ);
}
