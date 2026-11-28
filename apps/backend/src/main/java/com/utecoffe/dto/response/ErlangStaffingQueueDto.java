package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErlangStaffingQueueDto {
    private String algorithm;
    private Long storeId;
    private String storeName;
    private double peakArrivalRateCupsPerHour;
    private double singleBaristaServiceRateCupsPerHour;
    private double targetSlaSeconds;
    private double maxSlaBreachProbabilityPercent;
    private int currentBaristas;
    private int optimalBaristasRequired;
    private double currentDelayProbabilityPercent;
    private double optimalDelayProbabilityPercent;
    private double optimalAverageWaitSeconds;
    private double optimalSlaBreachProbabilityPercent;
    private double offeredLoadErlangs;
    private List<HeadcountScenario> staffingCurve;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HeadcountScenario {
        private int baristas;
        private double utilizationRho;
        private boolean stableQueue;
        private double erlangCWaitProbPercent;
        private double expectedWaitSeconds;
        private double slaBreachProbPercent;
    }
}
