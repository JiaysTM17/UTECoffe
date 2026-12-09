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
public class ParticleSwarmRoastDto {
    private String roastOrigin;
    private String algorithm;
    private int swarmSize;
    private int iterationsExecuted;
    private double optimalChargeTempC;
    private double optimalAirflowPct;
    private double optimalDevelopmentRatioPct;
    private double initialSwarmPenalty;
    private double convergedGlobalBestPenalty;
    private List<Double> convergenceTrace;
}
