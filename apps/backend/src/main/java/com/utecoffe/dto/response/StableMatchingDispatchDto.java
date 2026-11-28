package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StableMatchingDispatchDto {
    private Long storeId;
    private String storeName;
    private int matchedPairsCount;
    private int blockingPairsDetected;
    private boolean paretoStableVerified;
    private double averageCompatibilityUtility;
    private String algorithm;
    private List<MatchedAssignmentDto> baristaStationAssignments;
    private List<MatchedAssignmentDto> courierOrderAssignments;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MatchedAssignmentDto {
        private String proposerId;
        private String proposerName;
        private String receiverId;
        private String receiverName;
        private int proposerRankChoice;
        private int receiverRankChoice;
        private double compatibilityScore;
        private String assignmentRationale;
    }
}
