package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GrinderHopperPlanDto {
    private String algorithm;
    private Long storeId;
    private String storeName;
    private int activeGrinderHoppers;
    private int candidateOriginLotsEvaluated;
    private double totalDemandCoveragePercent;
    private double weightedFlavorAlignmentScore;
    private double naiveStaticLossScore;
    private double lossReductionPercent;
    private List<HopperSlotAssignment> selectedHoppers;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HopperSlotAssignment {
        private int hopperSlotIndex;
        private String originLotName;
        private String roastProfile;
        private double calibratedDoseGramPerShot;
        private double projectedDailyShots;
        private double hopperLoadGrams;
        private List<String> matchedMenuProducts;
    }
}
