package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParetoSkylineMenuDto {
    private String algorithm;
    private int itemsEvaluated;
    private int paretoOptimalCount;
    private int dominatedItemsCount;
    private List<SkylineMenuItem> paretoFrontier;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SkylineMenuItem {
        private Long productId;
        private String productName;
        private BigDecimal unitMarginVnd;
        private int demandVelocityScore;
        private int prepSpeedScore;
        private double crowdingDistance;
        private boolean paretoNonDominated;
        private String merchandisingVerdict;
    }
}
