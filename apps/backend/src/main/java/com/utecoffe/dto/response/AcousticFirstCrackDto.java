package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AcousticFirstCrackDto {
    private String algorithm;
    private int fftWindowSamples;
    private double samplingRateHz;
    private double lowMechanicalRumbleEnergy;
    private double crackBandSpectralEnergy;
    private double spectralCrackSnrDb;
    private boolean firstCrackDetected;
    private String acousticVerdict;
    private List<FrequencyBinPower> dominantSpectralPeaks;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FrequencyBinPower {
        private double frequencyHz;
        private double magnitudePower;
        private String acousticBand;
    }
}
