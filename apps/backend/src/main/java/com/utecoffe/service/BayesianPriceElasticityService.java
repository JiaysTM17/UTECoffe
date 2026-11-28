package com.utecoffe.service;

import com.utecoffe.dto.response.ElasticityMarkdownPlanDto;

public interface BayesianPriceElasticityService {
    ElasticityMarkdownPlanDto optimizeStoreMarkdownAndElasticity(Long storeId, Integer currentHourOverride);
}
