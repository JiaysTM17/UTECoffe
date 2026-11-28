package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MenuPcaBiplotDto {
    private String algorithm;
    private int itemsProjected;
    private double pc1ExplainedVariancePercent;
    private double pc2ExplainedVariancePercent;
    private double cumulativeTwoComponentPercent;
    private List<PcaItemProjection> projections;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PcaItemProjection {
        private Long productId;
        private String productName;
        private double pc1CommercialScore;
        private double pc2PrepIntensityScore;
        private String segmentCluster;
    }
}
