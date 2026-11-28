package com.utecoffe.service;

import com.utecoffe.dto.response.HmmCustomerStateReportDto;

public interface HmmCustomerStateService {
    HmmCustomerStateReportDto decodeCustomerCadenceStates(int limit);
}
