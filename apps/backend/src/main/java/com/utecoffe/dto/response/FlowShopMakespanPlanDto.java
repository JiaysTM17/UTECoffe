package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FlowShopMakespanPlanDto {
    private String algorithm;
    private Long storeId;
    private String storeName;
    private int activeTicketsCount;
    private int johnsonOptimalMakespanSeconds;
    private int fifoBaselineMakespanSeconds;
    private int makespanReductionSeconds;
    private double stage2IdleTimeSavedPercent;
    private List<ScheduledFlowTicket> optimalSequence;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ScheduledFlowTicket {
        private int sequenceOrder;
        private Long orderId;
        private String orderCode;
        private int stage1ExtractionSeconds;
        private int stage2FinishingSeconds;
        private int stage1CompletionSeconds;
        private int stage2CompletionSeconds;
        private int stage2IdleBeforeTicketSeconds;
        private String stationSummary;
    }
}
