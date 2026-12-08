package com.utecoffe.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WelchExperimentReportDto {
    private String experimentName;
    private String algorithm;
    private int sampleSizeControl;
    private int sampleSizeTreatment;
    private double controlMeanVnd;
    private double treatmentMeanVnd;
    private double welchTStatistic;
    private double satterthwaiteDegreesOfFreedom;
    private double twoTailedPValueApprox;
    private double hedgesGEffectSize;
    private boolean statisticallySignificantAt5Pct;
    private String decisionVerdict;
}
