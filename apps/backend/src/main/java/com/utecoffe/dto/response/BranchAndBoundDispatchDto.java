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
public class BranchAndBoundDispatchDto {
    private Long storeId;
    private String algorithm;
    private int ordersCount;
    private int ridersCount;
    private long nodesExplored;
    private long nodesPruned;
    private double pruningEfficiencyPercent;
    private double optimalTotalCostMinutes;
    private List<RiderOrderAssignment> assignments;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RiderOrderAssignment {
        private String orderCode;
        private String riderName;
        private double estimatedTransitMinutes;
        private double deadlineSlackMinutes;
    }
}
