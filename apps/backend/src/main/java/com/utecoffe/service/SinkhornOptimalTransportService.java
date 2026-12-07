package com.utecoffe.service;

import com.utecoffe.dto.response.SinkhornTransportPlanDto;

public interface SinkhornOptimalTransportService {
    SinkhornTransportPlanDto solveEntropicRoasteryTransport(double epsilon);
}
