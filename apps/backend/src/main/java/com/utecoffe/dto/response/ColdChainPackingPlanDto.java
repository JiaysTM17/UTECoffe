package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ColdChainPackingPlanDto {
    private String algorithm;
    private Long storeId;
    private String storeName;
    private int totalItemsPacked;
    private int binsActivatedCount;
    private double averageThermalSpaceUtilizationPercent;
    private int firstFitBaselineBinsCount;
    private int chillerShelvesSaved;
    private List<ChillerShelfBin> chillerShelves;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChillerShelfBin {
        private String shelfId;
        private String thermalZone;
        private int capacityUnits;
        private int usedUnits;
        private double utilizationPercent;
        private List<String> packedIngredientNames;
    }
}
