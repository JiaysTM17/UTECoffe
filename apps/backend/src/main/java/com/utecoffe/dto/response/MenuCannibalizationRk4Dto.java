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
public class MenuCannibalizationRk4Dto {
    private String algorithm;
    private int horizonDays;
    private double stepSizeH;
    private double netPortfolioLiftPercent;
    private List<ProductEcosystemCurve> ecosystems;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductEcosystemCurve {
        private String productName;
        private String roleTag;
        private double initialDailyCups;
        private double equilibriumDailyCups;
        private double deltaPercent;
    }
}
