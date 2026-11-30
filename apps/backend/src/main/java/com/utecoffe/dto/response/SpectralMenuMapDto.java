package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SpectralMenuMapDto {
    private String algorithm;
    private int nodesEmbedded;
    private double fiedlerAlgebraicConnectivity;
    private double thirdEigenvalue;
    private List<SpectralNodeCoord> coordinates;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SpectralNodeCoord {
        private Long productId;
        private String productName;
        private double fiedlerAxisX;
        private double thirdEigenvectorY;
        private int degreeCentrality;
        private String spectralQuadrant;
    }
}
