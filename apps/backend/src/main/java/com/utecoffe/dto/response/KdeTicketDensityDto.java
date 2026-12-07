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
public class KdeTicketDensityDto {
    private String algorithm;
    private int sampledOrders;
    private double silvermanBandwidthVnd;
    private double primaryModeVnd;
    private double secondaryGroupBuyModeVnd;
    private double integralCheckArea;
    private List<DensityGridPoint> curve;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DensityGridPoint {
        private double ticketAmountVnd;
        private double probabilityDensity;
        private boolean localPeakMode;
    }
}
