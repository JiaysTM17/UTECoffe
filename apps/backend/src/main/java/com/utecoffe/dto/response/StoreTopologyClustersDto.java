package com.utecoffe.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreTopologyClustersDto {
    private String algorithm;
    private int kClusters;
    private int storesClustered;
    private double meanSilhouetteScore;
    private double withinClusterSse;
    private List<StoreClusterMember> assignments;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StoreClusterMember {
        private Long storeId;
        private String storeName;
        private int clusterId;
        private String archetypeLabel;
        private BigDecimal observedAovVnd;
        private int totalSeats;
        private double itemSilhouetteScore;
    }
}
