package com.utecoffe.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BeverageThermodynamicsDto {
    private Long productId;
    private String productName;
    private String thermalMode; // HOT_EXTRACTION or ICED_IMMERSION
    private double ambientTemperatureC;
    private double initialBeverageTempC;
    private double predictedArrivalTempC;
    private int transitDurationMinutes;
    private double newtonCoolingConstantPerMin;
    private double iceMeltDilutionPercent;
    private double initialBrewTdsPercent;
    private double predictedArrivalTdsPercent;
    private double scaExtractionYieldPercent;
    private boolean withinScaGoldCupZone;
    private double sensoryPreservationIndex;
    private String packagingThermalSpec;
    private String baristaPreCompensationRecipe;
    private String algorithm;
}
