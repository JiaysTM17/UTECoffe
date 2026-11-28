package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CoffeeBlendFormulaDto {
    private String blendProfileName;
    private Map<String, Double> targetSensoryVector;
    private Map<String, Double> achievedSensoryVector;
    private double sensoryCosineMatchPercent;
    private double sensoryRmseError;
    private double targetCaffeineMgPerCup;
    private double achievedCaffeineMgPerCup;
    private double compositeScaCuppingScore;
    private BigDecimal greenBeanCostPerKgVnd;
    private BigDecimal doubleShot18gCostVnd;
    private int fistaIterationsConverged;
    private String recommendedExtractionRecipe;
    private String algorithm;
    private List<OriginComponentDto> components;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OriginComponentDto {
        private String originCode;
        private String beanName;
        private String regionTerroir;
        private double weightRatioPercent;
        private double gramsPer18gDoubleShot;
        private double gramsPer1KgRoastBatch;
        private double scaScore;
        private double caffeineMgPerGram;
        private BigDecimal costPerKgVnd;
    }
}
