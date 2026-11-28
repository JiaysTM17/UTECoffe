package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LinUcbDaypartSlateDto {
    private String algorithm;
    private String activeContextLabel;
    private double explorationAlpha;
    private double ridgeLambda;
    private List<LinUcbArmScore> rankedArms;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LinUcbArmScore {
        private int rank;
        private Long productId;
        private String productName;
        private double expectedContextReward;
        private double confidenceBonusWidth;
        private double ucbTotalScore;
        private String actionBadge;
    }
}
