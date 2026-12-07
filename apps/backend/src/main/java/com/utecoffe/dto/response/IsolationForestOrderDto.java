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
public class IsolationForestOrderDto {
    private String algorithm;
    private int forestSizeTrees;
    private int sampleSizeN;
    private int evaluatedOrders;
    private int flaggedOutliers;
    private double anomalyThreshold;
    private List<OrderIsolationScore> scores;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
public static class OrderIsolationScore {
        private String orderCode;
        private double finalAmountVnd;
        private double averagePathLength;
        private double anomalyScore01;
        private String verdict;
    }
}
