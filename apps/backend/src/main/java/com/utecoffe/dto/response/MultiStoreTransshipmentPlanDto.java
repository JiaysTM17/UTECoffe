package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MultiStoreTransshipmentPlanDto {
    private int totalStoresEvaluated;
    private int totalIngredientsBalanced;
    private int lateralTransferCount;
    private int emergencyDepotFallbackCount;
    private BigDecimal totalLateralTransferCostVnd;
    private BigDecimal emergencyPoBaselineCostVnd;
    private BigDecimal netLogisticsSavingsVnd;
    private String algorithm;
    private List<TransferOrderManifestDto> transferManifests;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TransferOrderManifestDto {
        private Long ingredientId;
        private String ingredientName;
        private String unit;
        private Long fromStoreId;
        private String fromStoreName;
        private Long toStoreId;
        private String toStoreName;
        private double transferQuantity;
        private double distanceKm;
        private int estimatedTransitMinutes;
        private BigDecimal transferCostVnd;
        private String fulfillmentType; // LATERAL_PEER_TRANSFER vs CENTRAL_ROASTERY_DISPATCH
    }
}
