package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReservationYieldPlanDto {
    private Long storeId;
    private String storeName;
    private String evaluatedTimeFormatted;
    private int requestedGuestCount;
    private int activeCompatibleTables;
    private int peakIntervalChromaticLoad;
    private double empiricalNoShowProbability;
    private int safeOverbookingAllowanceTables;
    private boolean desiredSlotAvailable;
    private String algorithm;
    private List<RecommendedTimeSlotDto> recommendedSlots;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RecommendedTimeSlotDto {
        private String slotTimeFormatted;
        private String slotIsoDateTime;
        private int offsetMinutesFromDesired;
        private int concurrentColoredChannelsUsed;
        private int freeCompatibleTables;
        private double slotYieldScore;
        private String recommendedTableNumber;
        private String slotBadge;
    }
}
