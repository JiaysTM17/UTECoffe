package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FraudRingGraphReportDto {
    private String algorithm;
    private int totalEntitiesAnalyzed;
    private int totalSharedAttributeEdges;
    private int suspiciousCollusionRingsCount;
    private int powerIterationSteps;
    private boolean pageRankConverged;
    private List<CollusionRingCluster> detectedRings;
    private List<RankedRiskNode> topRiskNodes;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CollusionRingCluster {
        private int clusterId;
        private int memberCount;
        private int sharedEdgeCount;
        private double edgeDensity;
        private double maxPageRankRiskScore;
        private String primaryLinkageVector;
        private String ringThreatLevel;
        private List<String> memberIdentifiers;
        private String recommendedMitigation;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RankedRiskNode {
        private String nodeId;
        private String nodeType;
        private String displayLabel;
        private int degreeCentrality;
        private double seedIntrinsicRisk;
        private double personalizedPageRankScore;
        private String riskVerdict;
    }
}
