package com.utecoffe.service;

import com.utecoffe.dto.response.Mg1QueueVarianceDto;

public interface PollaczekKhinchineQueueService {
    Mg1QueueVarianceDto analyzeEspressoQueueVariance(Long storeId);
}
