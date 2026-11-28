package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HoltWintersIntradayDto {
    private String algorithm;
    private Long storeId;
    private int daypartsPerCycle;
    private double alphaLevel;
    private double betaTrend;
    private double gammaSeason;
    private double nextDayTotalProjectedCups;
    private String peakDaypartLabel;
    private List<DaypartForecast> daypartForecasts;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DaypartForecast {
        private int daypartIndex;
        private String daypartWindow;
        private double seasonalFactor;
        private double projectedCups;
        private double sharePercent;
        private String prepReadinessAdvice;
    }
}
