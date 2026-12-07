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
public class AStarStreetRouteDto {
    private Long storeId;
    private String storeName;
    private String algorithm;
    private int gridSize;
    private int nodesExpanded;
    private double optimalPathCostMinutes;
    private double manhattanLowerBoundMinutes;
    private int pathStepsCount;
    private List<GridCoordinate> optimalPath;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GridCoordinate {
        private int row;
        private int col;
        private double cumulativeMinutes;
    }
}
