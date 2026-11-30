package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HmmCustomerStateReportDto {
    private String algorithm;
    private int customersEvaluated;
    private int championStateCount;
    private int driftingStateCount;
    private int dormantRiskCount;
    private List<CustomerViterbiProfile> profiles;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CustomerViterbiProfile {
        private Long userId;
        private String customerEmail;
        private int weeksObserved;
        private double viterbiPathLogLikelihood;
        private String currentDecodedHiddenState;
        private String previousDecodedHiddenState;
        private boolean silentDecayAlert;
        private double predictedNextWeekOrderProb;
        private List<String> viterbiStateTrajectory;
        private String retentionPlaybook;
    }
}
