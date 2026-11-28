package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OperationalAnomalyReportDto {
    private Long storeId;
    private String scopeName;
    private int evaluatedDaysCount;
    private BigDecimal medianDailyRevenueVnd;
    private BigDecimal madScaleVnd;
    private double cusumUpperStatistic;
    private double cusumLowerStatistic;
    private double cusumDecisionThreshold;
    private String cusumRegimeStatus; // STABLE_IN_CONTROL, UPWARD_SURGE_REGIME, DOWNWARD_DRIFT_ALERT
    private double sprtLogLikelihoodRatio;
    private double sprtUpperRejectBound;
    private double sprtLowerAcceptBound;
    private double observedFailureOrCancelRate;
    private String sprtDecisionVerdict; // ACCEPT_HEALTHY_H0, CONTINUE_SEQUENTIAL_SAMPLING, REJECT_H0_INCIDENT_ALERT
    private String executiveAdvisory;
    private String algorithm;
    private List<DailyAnomalyPointDto> flaggedAnomalies;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DailyAnomalyPointDto {
        private String date;
        private BigDecimal revenueVnd;
        private long orderCount;
        private double modifiedMadZScore;
        private double cusumPos;
        private double cusumNeg;
        private String anomalyType;
    }
}
