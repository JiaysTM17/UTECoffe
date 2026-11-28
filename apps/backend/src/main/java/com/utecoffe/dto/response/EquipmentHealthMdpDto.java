package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EquipmentHealthMdpDto {
    private String algorithm;
    private Long storeId;
    private double discountFactorGamma;
    private int valueIterationsConverged;
    private double bellmanResidual;
    private BigDecimal expectedLongRunMaintenanceCostPerCycleVnd;
    private List<MdpStatePolicy> statePolicies;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MdpStatePolicy {
        private int degradationStateIndex;
        private String machineStateLabel;
        private String optimalMaintenanceAction;
        private BigDecimal discountedValueFunctionVnd;
        private String maintenanceTimingGuidance;
    }
}
