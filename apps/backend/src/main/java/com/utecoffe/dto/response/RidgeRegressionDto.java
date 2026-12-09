package com.utecoffe.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RidgeRegressionDto {
    private String productSegment;
    private String algorithm;
    private int sampleObservations;
    private double ridgeLambda;
    private double intercept;
    private Map<String, Double> featureWeights;
    private double rSquared;
    private double rmseUnits;
    private double baselineDailyCupsForecast;
    private double hotDayPromoScenarioCups;
}
