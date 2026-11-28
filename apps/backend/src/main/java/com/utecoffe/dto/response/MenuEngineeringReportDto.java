package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MenuEngineeringReportDto {
    private Long storeId;
    private int totalMenuItemsAnalyzed;
    private double popularityBenchmarkPercent;
    private BigDecimal weightedAvgContributionMarginVnd;
    private int starsCount;
    private int plowhorsesCount;
    private int puzzlesCount;
    private int dogsCount;
    private BigDecimal totalProjectedMarginLiftVnd;
    private String algorithm;
    private List<MenuItemMatrixDto> items;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MenuItemMatrixDto {
        private Long productId;
        private String productName;
        private String productSlug;
        private String categoryName;
        private BigDecimal currentPriceVnd;
        private BigDecimal bomIngredientCogsVnd;
        private BigDecimal unitContributionMarginVnd;
        private double foodCostPercentage;
        private int unitsSoldCount;
        private double menuMixSharePercent;
        private double wilsonSatisfactionScore;
        private String quadrantClassification; // STAR, PLOWHORSE, PUZZLE, DOG
        private BigDecimal elasticityOptimalPriceVnd;
        private String strategicAction;
    }
}
