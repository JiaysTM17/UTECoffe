package com.utecoffe.service;

import com.utecoffe.dto.response.DtwStoreTrafficDto;

public interface DynamicTimeWarpingTrafficService {
    DtwStoreTrafficDto alignStoreTrafficCurves(Long referenceStoreId);
}
