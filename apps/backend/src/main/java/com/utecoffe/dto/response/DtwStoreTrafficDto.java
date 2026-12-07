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
public class DtwStoreTrafficDto {
    private Long referenceStoreId;
    private String referenceStoreName;
    private String algorithm;
    private int timeBinsPerDay;
    private List<StoreShapeSimilarity> pairwiseAlignments;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StoreShapeSimilarity {
        private Long targetStoreId;
        private String targetStoreName;
        private double euclideanDistance;
        private double dtwElasticDistance;
        private double elasticWarpGainPercent;
        private int estimatedPeakLagHours;
        private String operationalInsight;
    }
}
