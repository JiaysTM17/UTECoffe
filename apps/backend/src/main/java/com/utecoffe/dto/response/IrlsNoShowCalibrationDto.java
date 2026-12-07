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
public class IrlsNoShowCalibrationDto {
    private String algorithm;
    private int trainingSamples;
    private int newtonIrlsIterations;
    private double l2Regularization;
    private double finalBinaryLogLoss;
    private double rocAucConcordance;
    private List<FeatureCoefficient> coefficients;
    private List<BookingRiskScore> recentBookingScores;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FeatureCoefficient {
        private String featureName;
        private double logOddsBeta;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BookingRiskScore {
        private Long reservationId;
        private int guestCount;
        private double predictedNoShowProbability;
        private String depositAction;
    }
}
