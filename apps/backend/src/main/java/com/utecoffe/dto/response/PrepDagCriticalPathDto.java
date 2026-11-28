package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PrepDagCriticalPathDto {
    private String algorithm;
    private String signatureDrinkName;
    private int totalPrepNodes;
    private int makespanSeconds;
    private int naiveSerialSeconds;
    private double parallelismSpeedupPercent;
    private List<String> criticalPathSequence;
    private List<DagTaskSchedule> taskSchedules;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DagTaskSchedule {
        private String taskId;
        private String taskName;
        private int durationSeconds;
        private int earlyStartSec;
        private int earlyFinishSec;
        private int lateStartSec;
        private int totalSlackSec;
        private boolean criticalPathTask;
    }
}
