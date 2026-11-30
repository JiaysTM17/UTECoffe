package com.utecoffe.service;

import com.utecoffe.dto.response.MarkowitzMenuFrontierDto;

public interface QuadraticMarkowitzMenuService {
    MarkowitzMenuFrontierDto optimizeMenuPortfolio(double riskAversionLambda);
}
