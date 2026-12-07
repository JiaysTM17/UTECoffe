package com.utecoffe.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mg1QueueVarianceDto {
    private Long storeId;
    private String storeName;
    private String algorithm;
    private int sampledOrdersCount;
    private double arrivalRatePerMinute;
    private double meanServiceTimeMinutes;
    private double serviceStdDevMinutes;
    private double squaredCoefficientOfVariationCv2;
    private double serverUtilizationRho;
    private double expectedWaitMinutesWq;
    private double expectedTotalSystemMinutesW;
    private double expectedQueueLengthLq;
    private double waitMinutesIfStdDevReduced35Pct;
    private double varianceReductionGainPercent;
    private String operationalAdvice;
}
