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
public class AgglomerativeClusterDto {
    private String algorithm;
    private int totalProductsAnalyzed;
    private int targetClusterCount;
    private double averageSilhouetteScore;
    private List<DendrogramMergeStep> mergeHistory;
    private List<ClusterGroup> clusters;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DendrogramMergeStep {
        private int step;
        private String leftGroup;
        private String rightGroup;
        private double wardMergeDistance;
        private int mergedSize;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ClusterGroup {
        private int clusterId;
        private String centroidLabel;
        private List<String> beverageNames;
    }
}
