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
public class FloydWarshallNetworkDto {
    private String algorithm;
    private int storeNodesCount;
    private Long optimalGraphCenterStoreId;
    private String optimalGraphCenterStoreName;
    private double networkRadiusMinutes;
    private double networkDiameterMinutes;
    private List<StoreCentralityNode> centralities;
    private List<ShortestRelayPair> longestCriticalRelays;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StoreCentralityNode {
        private Long storeId;
        private String storeName;
        private double eccentricityMinutes;
        private double averageTransferMinutes;
        private boolean graphCenter;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShortestRelayPair {
        private String fromStore;
        private String toStore;
        private double minTransitMinutes;
        private List<String> hopPath;
    }
}
