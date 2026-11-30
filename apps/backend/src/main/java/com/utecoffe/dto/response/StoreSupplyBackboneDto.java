package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreSupplyBackboneDto {
    private String algorithm;
    private int storesConnected;
    private int mstEdgesCount;
    private double mstTotalBackboneKm;
    private double naiveHubStarTotalKm;
    private double routeDistanceSavingsPercent;
    private List<BackboneLink> mstLinks;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BackboneLink {
        private Long fromStoreId;
        private String fromStoreName;
        private Long toStoreId;
        private String toStoreName;
        private double haversineKm;
        private String linkRole;
    }
}
