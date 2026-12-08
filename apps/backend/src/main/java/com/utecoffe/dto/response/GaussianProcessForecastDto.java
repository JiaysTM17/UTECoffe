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
public class GaussianProcessForecastDto {
    private Long storeId;
    private String storeName;
    private String algorithm;
    private double rbfLengthScale;
    private double noiseVarianceSigmaSq;
    private int observedControlHours;
    private List<PosteriorPredictionPoint> predictions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PosteriorPredictionPoint {
        private double hourOfDay;
        private double posteriorMeanOccupancyPct;
        private double posteriorStdDevPct;
        private double ci95LowerPct;
        private double ci95UpperPct;
    }
}
