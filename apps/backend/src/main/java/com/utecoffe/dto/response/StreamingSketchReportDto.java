package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StreamingSketchReportDto {
    private String algorithm;
    private int hllPrecisionBitsP;
    private int hllRegistersCountM;
    private double theoreticalHllStdErrorPercent;
    private int cmsRowsD;
    private int cmsWidthW;
    private long totalEventsIngested;
    private long hllEstimatedUniqueCustomers;
    private long exactUniqueCustomers;
    private double hllRelativeErrorPercent;
    private int sketchMemoryFootprintBytes;
    private List<HeavyHitterBeverage> heavyHitters;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class HeavyHitterBeverage {
        private Long productId;
        private String productName;
        private long cmsUpperBoundCups;
        private long exactCupsCount;
        private double frequencySharePercent;
        private String tierBadge;
    }
}
