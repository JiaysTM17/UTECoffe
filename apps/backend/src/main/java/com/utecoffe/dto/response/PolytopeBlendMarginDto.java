package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PolytopeBlendMarginDto {
    private String algorithm;
    private int originComponents;
    private double chebyshevToleranceRadius;
    private double resultingAcidity;
    private double resultingBody;
    private double resultingSweetness;
    private List<OriginBlendShare> blendWeights;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OriginBlendShare {
        private String originName;
        private double weightPercent;
        private double acidityScore;
        private double bodyScore;
        private double sweetnessScore;
    }
}
