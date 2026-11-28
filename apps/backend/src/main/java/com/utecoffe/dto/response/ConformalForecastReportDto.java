package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConformalForecastReportDto {
    private String algorithm;
    private Long storeId;
    private double coverageLevelPercent;
    private double conformalNonConformityQuantileVnd;
    private double holtLevelVnd;
    private double holtDailyTrendVnd;
    private BigDecimal totalProjected7DayRevenueVnd;
    private BigDecimal totalLowerBound90Vnd;
    private BigDecimal totalUpperBound90Vnd;
    private List<DailyConformalInterval> horizonForecasts;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DailyConformalInterval {
        private int dayAhead;
        private String dateLabel;
        private BigDecimal pointForecastVnd;
        private BigDecimal lowerBound90Vnd;
        private BigDecimal upperBound90Vnd;
        private int projectedCupLoad;
        private String staffingAlert;
    }
}
