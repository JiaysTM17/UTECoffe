package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IngredientCusumAuditDto {
    private String algorithm;
    private Long storeId;
    private double referenceSlackK;
    private double decisionThresholdH;
    private int ingredientsMonitored;
    private int alarmsTriggered;
    private List<IngredientCusumTrace> ingredientAudits;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class IngredientCusumTrace {
        private Long ingredientId;
        private String ingredientName;
        private String unit;
        private int logSamplesObserved;
        private double maxUpperCusumSPlus;
        private double maxLowerCusumSMinus;
        private double estimatedMeanShiftSigma;
        private boolean alarmTriggered;
        private String driftDiagnosis;
    }
}
