package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WsptAdmissionPacingDto {
    private String algorithm;
    private Long storeId;
    private int activeTicketsInQueue;
    private double estimatedQueueClearingMinutes;
    private double weightedCompletionTimeScore;
    private double fifoWeightedCompletionScore;
    private double delayCostReductionPercent;
    private boolean surgeThrottleRecommended;
    private String throttleAdvice;
    private List<WsptScheduledTicket> scheduledQueue;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WsptScheduledTicket {
        private int dispatchSequence;
        private String orderCode;
        private double priorityWeight;
        private double estimatedPrepSeconds;
        private double wsptRatio;
        private double projectedCompletionSeconds;
    }
}
