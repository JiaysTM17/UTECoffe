package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreFlowBottleneckDto {
    private String algorithm;
    private Long storeId;
    private int networkNodes;
    private int maxHourlyCupsCapacity;
    private double observedHourlyDemandCups;
    private double headroomPercent;
    private String bottleneckUpgradeRecommendation;
    private List<MinCutBottleneckEdge> minCutBottleneckEdges;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MinCutBottleneckEdge {
        private String fromStation;
        private String toStation;
        private int saturatedCapacityCupsPerHour;
        private int marginalThroughputGainOnExpand;
    }
}
