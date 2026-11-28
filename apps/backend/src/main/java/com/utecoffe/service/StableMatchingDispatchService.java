package com.utecoffe.service;

import com.utecoffe.dto.response.StableMatchingDispatchDto;

public interface StableMatchingDispatchService {
    StableMatchingDispatchDto computeStableStoreDispatch(Long storeId);
}
