package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MenuCommunityGraphDto {
    private String algorithm;
    private int nodesEvaluated;
    private int coPurchaseEdges;
    private int communitiesDiscovered;
    private double modularityQScore;
    private List<TastingCommunity> communities;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TastingCommunity {
        private int communityId;
        private String communityLabel;
        private int memberCount;
        private double internalEdgeWeight;
        private List<String> memberProducts;
        private String bundleStrategy;
    }
}
