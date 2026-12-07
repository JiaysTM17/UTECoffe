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
public class BaristaLearningCurveDto {
    private Long storeId;
    private String storeName;
    private String algorithm;
    private int lmIterationsRun;
    private double fittedAsymptoteMinutesTMin;
    private double fittedInitialMinutesT0;
    private double learningExponentB;
    private double learningRatePercent;
    private double residualRmseMinutes;
    private int shiftsNeededForTargetSla;
    private List<CurveFitPoint> curvePoints;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CurveFitPoint {
        private int shiftNumber;
        private double observedMinutes;
        private double fittedMinutes;
    }
}
