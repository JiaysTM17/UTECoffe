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
public class SopSequenceAlignmentDto {
    private String drinkType;
    private String algorithm;
    private int alignmentScore;
    private double sopAdherencePercent;
    private int lcsMatchedSteps;
    private List<String> referenceSopSteps;
    private List<String> observedBaristaSteps;
    private List<String> alignedTrace;
}
