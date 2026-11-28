package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LatentFactorRecommendationDto {
    private String algorithm;
    private Long targetUserId;
    private int latentDimensionsK;
    private int alsEpochs;
    private double observedMatrixRmse;
    private double globalMeanRating;
    private List<Double> userLatentVector;
    private List<PredictedItemScore> topRecommendations;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PredictedItemScore {
        private Long productId;
        private String productName;
        private BigDecimal basePriceVnd;
        private double predictedAffinityScore;
        private double itemBiasTerm;
        private String dominantLatentTrait;
        private List<Double> itemLatentVector;
    }
}
