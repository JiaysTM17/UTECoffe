package com.utecoffe.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MerkleAuditProofDto {
    private String ledgerScope;
    private int totalLeavesHashed;
    private int treeHeight;
    private String merkleRootHash;
    private int inspectedLeafIndex;
    private String inspectedRecordSummary;
    private String inspectedLeafHash;
    private boolean cryptographicProofVerified;
    private String algorithm;
    private List<ProofStepDto> inclusionProofPath;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProofStepDto {
        private int level;
        private String siblingPosition; // LEFT or RIGHT
        private String siblingHash;
    }
}
