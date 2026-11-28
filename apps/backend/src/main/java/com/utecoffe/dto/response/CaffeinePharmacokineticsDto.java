package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CaffeinePharmacokineticsDto {
    private String algorithm;
    private Long userId;
    private double cyp1a2HalfLifeHours;
    private double absorptionRateKaPerHour;
    private double eliminationRateKePerHour;
    private int targetBedtimeHour;
    private double maxSleepSafeBedtimeThresholdMg;
    private double totalConsumedTodayMg;
    private double currentActiveSystemicCaffeineMg;
    private double projectedBedtimeResidualMg;
    private double remainingSleepSafeCaffeineBudgetMg;
    private String physiologicalState;
    private String sleepHygieneAdvisory;
    private List<HourlyPlasmaPoint> circadianCurve;
    private List<SleepSafeBeverageOption> recommendedBeverages;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HourlyPlasmaPoint {
        private int hourOfDay;
        private String timeLabel;
        private double activeSystemicMg;
        private double plasmaConcentrationMgPerL;
        private String zone;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SleepSafeBeverageOption {
        private Long productId;
        private String productName;
        private BigDecimal basePriceVnd;
        private double estimatedCaffeineMg;
        private double projectedBedtimeMgIfConsumedNow;
        private boolean sleepSafeVerified;
        private double compositeScore;
        private String recommendationBadge;
    }
}
