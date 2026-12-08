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
public class HuffmanModifierCodecDto {
    private String algorithm;
    private double shannonEntropyBitsPerSymbol;
    private double huffmanAvgBitsPerSymbol;
    private double fixed3BitBaseline;
    private double compressionSavingsPercent;
    private double codingRedundancyBits;
    private List<CodewordEntry> codebook;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CodewordEntry {
        private String modifierToken;
        private double probability;
        private String prefixBitCode;
        private int bitLength;
    }
}
