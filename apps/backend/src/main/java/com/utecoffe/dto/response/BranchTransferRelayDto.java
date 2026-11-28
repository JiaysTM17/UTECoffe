package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BranchTransferRelayDto {
    private String algorithm;
    private Long sourceStoreId;
    private String sourceStoreName;
    private int branchesEvaluated;
    private BigDecimal averageRelayCostSavingsVnd;
    private List<RelayRoutePlan> routes;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RelayRoutePlan {
        private Long destinationStoreId;
        private String destinationStoreName;
        private List<String> optimalHopPath;
        private BigDecimal optimalLandedCostVnd;
        private BigDecimal directDispatchCostVnd;
        private BigDecimal savingsVnd;
    }
}
