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
public class SinkhornTransportPlanDto {
    private String algorithm;
    private double entropicEpsilon;
    private int sinkhornIterations;
    private double marginalErrorL1;
    private double entropicWassersteinCostKgKm;
    private double totalSuppliedKg;
    private List<TransportArc> allocations;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransportArc {
        private String roasterySource;
        private Long destinationStoreId;
        private String destinationStoreName;
        private double distanceKm;
        private double transportMassKg;
    }
}
