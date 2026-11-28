package com.utecoffe.service;

import com.utecoffe.dto.response.EquipmentHealthMdpDto;

public interface EspressoEquipmentMdpService {
    EquipmentHealthMdpDto solveMaintenanceMdp(Long storeId, double discountGamma);
}
