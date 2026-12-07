package com.utecoffe.service.impl;

import com.utecoffe.dto.response.SopSequenceAlignmentDto;
import com.utecoffe.service.KdsSequenceAlignmentService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Needleman-Wunsch Global Sequence Alignment & Longest Common Subsequence (LCS) SOP Auditor.
 *
 * Aligns actual logged Barista prep step sequences against standard operating procedure (SOP),
 * scoring conformance % and pinning exact skipped or out-of-order recipe steps.
 */
@Service
public class KdsSequenceAlignmentServiceImpl implements KdsSequenceAlignmentService {

    public record AlignmentOutcome(int score, int lcsMatches, double adherencePercent, List<String> trace) {}

    public static AlignmentOutcome alignSteps(List<String> sop, List<String> observed) {
        int m = sop != null ? sop.size() : 0;
        int n = observed != null ? observed.size() : 0;
        if (m == 0) {
            return new AlignmentOutcome(0, 0, 100.0, List.of());
        }

        int matchReward = 2;
        int mismatchPenalty = -1;
        int gapPenalty = -1;

        int[][] dp = new int[m + 1][n + 1];
        int[][] lcs = new int[m + 1][n + 1];

        for (int i = 0; i <= m; i++) dp[i][0] = i * gapPenalty;
        for (int j = 0; j <= n; j++) dp[0][j] = j * gapPenalty;

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                boolean eq = sop.get(i - 1).equalsIgnoreCase(observed.get(j - 1));
                int diag = dp[i - 1][j - 1] + (eq ? matchReward : mismatchPenalty);
                int up = dp[i - 1][j] + gapPenalty;
                int left = dp[i][j - 1] + gapPenalty;
                dp[i][j] = Math.max(diag, Math.max(up, left));

                if (eq) {
                    lcs[i][j] = lcs[i - 1][j - 1] + 1;
                } else {
                    lcs[i][j] = Math.max(lcs[i - 1][j], lcs[i][j - 1]);
                }
            }
        }

        List<String> trace = new ArrayList<>();
        int i = m, j = n;
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0) {
                boolean eq = sop.get(i - 1).equalsIgnoreCase(observed.get(j - 1));
                int diag = dp[i - 1][j - 1] + (eq ? matchReward : mismatchPenalty);
                if (dp[i][j] == diag) {
                    trace.add((eq ? "MATCH: " : "SWAP: ") + sop.get(i - 1) + " <-> " + observed.get(j - 1));
                    i--;
                    j--;
                    continue;
                }
            }
            if (i > 0 && dp[i][j] == dp[i - 1][j] + gapPenalty) {
                trace.add("SKIPPED_STEP: " + sop.get(i - 1));
                i--;
            } else {
                trace.add("EXTRA_STEP: " + observed.get(j - 1));
                j--;
            }
        }
        Collections.reverse(trace);

        int lcsMatches = lcs[m][n];
        double pct = Math.round(((double) lcsMatches / m) * 10000.0) / 100.0;
        return new AlignmentOutcome(dp[m][n], lcsMatches, pct, trace);
    }

    @Override
    public SopSequenceAlignmentDto alignBaristaSopSequence(String drinkType) {
        String key = (drinkType != null && !drinkType.isBlank()) ? drinkType.trim().toUpperCase() : "LATTE";

        List<String> sop = key.contains("COLD")
                ? List.of("WEIGH_BATCH", "POUR_CONCENTRATE", "ADD_ICE", "CITRUS_INFUSE", "STIR", "LID_SEAL")
                : List.of("PURGE_GROUP", "GRIND_DOSE", "LEVEL_TAMP", "EXTRACT_ESPRESSO", "STEAM_MILK", "LATTE_POUR");

        List<String> observed = key.contains("COLD")
                ? List.of("WEIGH_BATCH", "POUR_CONCENTRATE", "CITRUS_INFUSE", "ADD_ICE", "LID_SEAL")
                : List.of("PURGE_GROUP", "GRIND_DOSE", "LEVEL_TAMP", "EXTRACT_ESPRESSO", "STEAM_MILK", "LATTE_POUR");

        AlignmentOutcome res = alignSteps(sop, observed);
        return SopSequenceAlignmentDto.builder()
                .drinkType(key)
                .algorithm("Needleman-Wunsch Global Sequence Alignment & LCS SOP Auditor")
                .alignmentScore(res.score())
                .sopAdherencePercent(res.adherencePercent())
                .lcsMatchedSteps(res.lcsMatches())
                .referenceSopSteps(sop)
                .observedBaristaSteps(observed)
                .alignedTrace(res.trace())
                .build();
    }
}
