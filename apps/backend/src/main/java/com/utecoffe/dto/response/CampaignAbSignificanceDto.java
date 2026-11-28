package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CampaignAbSignificanceDto {
    private String algorithm;
    private int controlOrdersCount;
    private int promoOrdersCount;
    private BigDecimal controlMedianAovVnd;
    private BigDecimal promoMedianAovVnd;
    private BigDecimal hodgesLehmannMedianLiftVnd;
    private double mannWhitneyUStatistic;
    private double standardizedZScore;
    private double twoSidedPValue;
    private boolean statisticallySignificantAtAlpha05;
    private String decisionVerdict;
}
