package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClarkeWrightFleetPlanDto {
    private String algorithm;
    private Long storeId;
    private String storeName;
    private int pendingDeliveryOrders;
    private int maxCupsPerThermalBox;
    private int slaWindowMinutes;
    private int ridersDispatched;
    private double naiveRadialDistanceKm;
    private double consolidatedFleetDistanceKm;
    private double fleetSavingsPercent;
    private List<CourierRouteTour> riderTours;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CourierRouteTour {
        private int riderIndex;
        private int orderCount;
        private int totalCupsLoaded;
        private double routeDistanceKm;
        private int estimatedDurationMinutes;
        private double minCupThermalFreshness;
        private List<String> orderedOrderCodes;
        private String routeSummary;
    }
}
