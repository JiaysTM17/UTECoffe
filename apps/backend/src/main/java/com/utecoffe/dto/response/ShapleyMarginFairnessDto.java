package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShapleyMarginFairnessDto {
    private String algorithm;
    private int coalitionPlayers;
    private BigDecimal grandCoalitionSynergyValueVnd;
    private BigDecimal standAloneSumVnd;
    private BigDecimal superadditiveSynergyBonusVnd;
    private List<ShapleyPillarShare> shapleyAttributions;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ShapleyPillarShare {
        private String pillarName;
        private BigDecimal standAloneValueVnd;
        private BigDecimal shapleyAttributionVnd;
        private double efficiencySharePercent;
        private BigDecimal synergyGainOverSoloVnd;
    }
}
