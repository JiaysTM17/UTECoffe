package com.utecoffe.service;

import com.utecoffe.dto.response.KdeTicketDensityDto;

public interface KernelDensityTicketService {
    KdeTicketDensityDto estimateTicketDensityKde(Long storeId);
}
