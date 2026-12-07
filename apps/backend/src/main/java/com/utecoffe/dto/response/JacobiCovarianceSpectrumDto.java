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
public class JacobiCovarianceSpectrumDto {
    private String algorithm;
    private int matrixDimension;
    private int jacobiSweepsUsed;
    private double residualOffDiagonalNorm;
    private double covarianceTrace;
    private double conditionNumberKappa;
    private List<EigenAxisFactor> eigenFactors;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EigenAxisFactor {
        private int factorRank;
        private double eigenvalue;
        private double varianceSharePercent;
        private String dominantCategory;
    }
}
