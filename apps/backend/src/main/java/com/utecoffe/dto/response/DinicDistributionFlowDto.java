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
public class DinicDistributionFlowDto {
    private String networkScope;
    private String algorithm;
    private int nodeCount;
    private int directedArcCount;
    private int levelGraphPhases;
    private double maxDailyLitersThroughput;
    private double totalRequestedDemandLiters;
    private double serviceFulfillmentRatioPct;
    private List<HubArcFlow> saturatedBottlenecks;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HubArcFlow {
        private String fromNode;
        private String toNode;
        private double flowLiters;
        private double capacityLiters;
    }
}
