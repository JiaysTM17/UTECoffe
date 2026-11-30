package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MenuPageRankReportDto {
    private String algorithm;
    private double dampingFactorAlpha;
    private int nodesEvaluated;
    private int directedEdges;
    private int iterationsConverged;
    private double residualL1Norm;
    private List<ProductInfluenceNode> rankedProducts;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProductInfluenceNode {
        private int rank;
        private Long productId;
        private String productName;
        private double pageRankScore;
        private double normalizedAuthorityPercent;
        private int outDegreeTransitions;
        private String strategicRole;
    }
}
