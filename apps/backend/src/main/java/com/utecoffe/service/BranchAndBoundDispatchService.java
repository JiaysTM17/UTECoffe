package com.utecoffe.service;

import com.utecoffe.dto.response.BranchAndBoundDispatchDto;

public interface BranchAndBoundDispatchService {
    BranchAndBoundDispatchDto solveExactTimedDispatch(Long storeId);
}
