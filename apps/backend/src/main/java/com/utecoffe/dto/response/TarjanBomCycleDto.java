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
public class TarjanBomCycleDto {
    private String algorithm;
    private int totalNodes;
    private int totalDirectedEdges;
    private int stronglyConnectedComponentsCount;
    private int cyclicComponentsCount;
    private String integrityStatus;
    private List<SccCluster> components;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SccCluster {
        private int componentIndex;
        private boolean circularCycle;
        private List<String> memberNodes;
    }
}
