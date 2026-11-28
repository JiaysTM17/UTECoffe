package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HungarianAssignmentPlanDto {
    private String algorithm;
    private Long storeId;
    private String storeName;
    private int ordersEvaluated;
    private int couriersEvaluated;
    private double optimalTotalCostScore;
    private double greedyBaselineCostScore;
    private double costReductionPercent;
    private boolean zeroSlackComplementarityVerified;
    private List<CourierOrderAssignment> assignments;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CourierOrderAssignment {
        private Long orderId;
        private String orderCode;
        private String courierId;
        private String courierName;
        private double estimatedDistanceKm;
        private double estimatedEtaMinutes;
        private double assignmentCostScore;
        private String dispatchRationale;
    }
}
