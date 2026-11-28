package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SpatialHuffCatchmentDto {
    private String algorithm;
    private double attractivenessExponentAlpha;
    private double distanceFrictionLambda;
    private int activeStoresEvaluated;
    private int urbanDemandZonesEvaluated;
    private double networkCurrentCapturedDailyCups;
    private double weiszfeldGeodesicCentroidLat;
    private double weiszfeldGeodesicCentroidLon;
    private ExpansionSiteCandidate optimalNextFlagshipSite;
    private List<StoreCatchmentMetrics> storeCatchments;
    private List<ExpansionSiteCandidate> candidateExpansionSites;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StoreCatchmentMetrics {
        private Long storeId;
        private String storeName;
        private double latitude;
        private double longitude;
        private double compositeAttractivenessScore;
        private double marketSharePercent;
        private double expectedDailyCapturedCups;
        private double cannibalizationExposurePercent;
        private String nearestSiblingStoreName;
        private double nearestSiblingDistanceKm;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExpansionSiteCandidate {
        private String zoneLabel;
        private double latitude;
        private double longitude;
        private double grossCapturedDailyCups;
        private double cannibalizedExistingCups;
        private double netIncrementalDailyCups;
        private double cannibalizationRatePercent;
        private String strategicVerdict;
    }
}
