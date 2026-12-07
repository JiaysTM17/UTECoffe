package com.utecoffe.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Exp3StoreRoutingDto {
    private String algorithm;
    private double explorationGamma;
    private int simulationRounds;
    private Long recommendedHubStoreId;
    private String recommendedHubStoreName;
    private double expectedCumulativeReward;
    private List<StoreArmWeight> storeArms;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StoreArmWeight {
        private Long storeId;
        private String storeName;
        private double selectionProbability;
        private double expWeight;
        private double observedFulfillmentReward;
    }
}
