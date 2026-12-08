package com.utecoffe.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NelderMeadPourOverDto {
    private String dripperProfile;
    private String algorithm;
    private int simplexIterations;
    private double initialSensoryScore;
    private double convergedSensoryScore;
    private double optimalBloomWaterRatio;
    private double optimalBloomSeconds;
    private double optimalPourIntervalSeconds;
    private double simplexDiameterFinal;
}
