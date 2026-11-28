package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewSentimentNbDto {
    private String algorithm;
    private int reviewsAnalyzed;
    private int positiveCount;
    private int neutralCount;
    private int criticalDefectCount;
    private double positiveSharePercent;
    private List<ClassifiedReviewItem> classifications;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ClassifiedReviewItem {
        private Long reviewId;
        private Long productId;
        private int starRating;
        private String commentExcerpt;
        private String predictedSentiment;
        private double posteriorConfidencePercent;
    }
}
