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
public class NmfFlavorTopicDto {
    private String algorithm;
    private int productsAnalyzed;
    private int latentTopics;
    private int iterationsRun;
    private double frobeniusReconstructionError;
    private double varianceExplainedProxy;
    private List<FlavorTopicBasis> topics;
    private List<ProductTopicAssignment> productEmbeddings;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FlavorTopicBasis {
        private int topicIndex;
        private String topicLabel;
        private List<String> dominantAxes;
        private List<Double> sensoryWeights;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductTopicAssignment {
        private Long productId;
        private String productName;
        private int dominantTopicIndex;
        private String dominantTopicLabel;
        private double dominantLoad;
        private List<Double> topicActivations;
    }
}
