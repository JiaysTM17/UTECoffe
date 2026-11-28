package com.utecoffe.dto.response;

import com.utecoffe.entity.Product;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContextualRecommendationDto {
    private Long productId;
    private String productName;
    private String productSlug;
    private String productImageUrl;
    private BigDecimal basePrice;
    private String categoryName;
    private String circadianContextWindow;
    private double collaborativeFilteringScore;
    private double sensoryAffinityScore;
    private double circadianMatchScore;
    private double ucbExplorationBonus;
    private double hybridCompositeScore;
    private String recommendationBadge;
    private String explainableReason;
    private Product product;
    private List<String> matchedTastingTags;
}
