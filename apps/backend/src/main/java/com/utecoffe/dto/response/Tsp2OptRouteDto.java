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
public class Tsp2OptRouteDto {
    private Long hubStoreId;
    private String hubStoreName;
    private String algorithm;
    private int totalStops;
    private int twoOptSwapsApplied;
    private double initialNearestNeighborKm;
    private double optimized2OptKm;
    private double distanceSavedKm;
    private double improvementPercent;
    private List<RouteStopNode> orderedTour;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RouteStopNode {
        private int sequenceOrder;
        private String stopCode;
        private String label;
        private double latitude;
        private double longitude;
        private double legDistanceKm;
        private double cumulativeKm;
    }
}
