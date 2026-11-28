package com.utecoffe.service;

import com.utecoffe.dto.response.MerkleAuditProofDto;

public interface MerkleLedgerIntegrityService {
    MerkleAuditProofDto auditLedgerAndGenerateProof(String scope, int leafIndex);
}
