package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonteCarloRushSimulationDto {
    private Long storeId;
    private String storeName;
    private int simulationReplications;
    private int simulatedWindowMinutes;
    private int activeBaristasSimulated;
    private double expectedArrivalsMean;
    private double meanCustomerWaitMinutes;
    private double medianWaitMinutesP50;
    private double valueAtRiskWaitMinutesP95;
    private double conditionalTailExpectationCvarP95;
    private double queueBalkingRatePercent;
    private double anyStockoutProbabilityPercent;
    private String capacityResilienceGrade;
    private String algorithm;
    private List<IngredientStockoutRiskDto> ingredientStockoutRisks;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class IngredientStockoutRiskDto {
        private Long ingredientId;
        private String ingredientName;
        private String unit;
        private double currentStock;
        private double p95RushConsumption;
        private double stockoutProbabilityPercent;
        private String riskStatus;
    }
}
