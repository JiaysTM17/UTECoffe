package com.utecoffe.service;

import com.utecoffe.dto.response.MarkovClvSummaryDto;

public interface CustomerLifetimeValueService {
    MarkovClvSummaryDto evaluatePortfolioMarkovClv(int horizonMonths);
}
