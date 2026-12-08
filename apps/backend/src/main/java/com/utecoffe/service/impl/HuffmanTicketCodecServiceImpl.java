package com.utecoffe.service.impl;

import com.utecoffe.dto.response.HuffmanModifierCodecDto;
import com.utecoffe.service.HuffmanTicketCodecService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Greedy Min-Heap Huffman Prefix-Free Optical Codebook Builder for POS/KDS Drink Modifiers.
 *
 * Provably minimizes expected bits/symbol E[L] bounded tightly within [H(X), H(X) + 1).
 */
@Service
public class HuffmanTicketCodecServiceImpl implements HuffmanTicketCodecService {

    private static final class HNode implements Comparable<HNode> {
        final String token;
        final double freq;
        final HNode left;
        final HNode right;
        final int tieId;

        HNode(String token, double freq, HNode left, HNode right, int tieId) {
            this.token = token;
            this.freq = freq;
            this.left = left;
            this.right = right;
            this.tieId = tieId;
        }

        @Override
        public int compareTo(HNode o) {
            int cmp = Double.compare(this.freq, o.freq);
            return cmp != 0 ? cmp : Integer.compare(this.tieId, o.tieId);
        }
    }

    public record HuffmanOutcome(double entropyBits, double avgBitsPerSymbol, Map<String, String> codes) {}

    public static HuffmanOutcome buildHuffmanCodec(Map<String, Double> symbolWeights) {
        if (symbolWeights == null || symbolWeights.isEmpty()) {
            return new HuffmanOutcome(0.0, 0.0, Map.of());
        }

        double total = symbolWeights.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total <= 0) {
            return new HuffmanOutcome(0.0, 0.0, Map.of());
        }

        PriorityQueue<HNode> pq = new PriorityQueue<>();
        int nextId = 0;
        double entropy = 0.0;
        Map<String, Double> probs = new LinkedHashMap<>();

        for (Map.Entry<String, Double> e : symbolWeights.entrySet()) {
            double p = e.getValue() / total;
            probs.put(e.getKey(), p);
            if (p > 1e-12) {
                entropy -= p * (Math.log(p) / Math.log(2.0));
            }
            pq.offer(new HNode(e.getKey(), p, null, null, nextId++));
        }

        if (pq.size() == 1) {
            HNode only = pq.poll();
            return new HuffmanOutcome(0.0, 1.0, Map.of(only.token, "0"));
        }

        while (pq.size() > 1) {
            HNode a = pq.poll();
            HNode b = pq.poll();
            pq.offer(new HNode(null, a.freq + b.freq, a, b, nextId++));
        }

        Map<String, String> codes = new LinkedHashMap<>();
        traverseCodes(pq.poll(), "", codes);

        double avgLen = 0.0;
        for (Map.Entry<String, Double> e : probs.entrySet()) {
            avgLen += e.getValue() * codes.getOrDefault(e.getKey(), "").length();
        }
        return new HuffmanOutcome(round4(entropy), round4(avgLen), codes);
    }

    private static void traverseCodes(HNode node, String prefix, Map<String, String> out) {
        if (node == null) return;
        if (node.token != null) {
            out.put(node.token, prefix.isEmpty() ? "0" : prefix);
            return;
        }
        traverseCodes(node.left, prefix + "0", out);
        traverseCodes(node.right, prefix + "1", out);
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    @Override
    public HuffmanModifierCodecDto encodeKdsModifiersHuffman() {
        Map<String, Double> freqs = new LinkedHashMap<>();
        freqs.put("STD_SUGAR_100", 0.38);
        freqs.put("LESS_ICE_50", 0.24);
        freqs.put("PEARL_BOBA", 0.14);
        freqs.put("CHEESE_FOAM", 0.09);
        freqs.put("OAT_MILK_SUB", 0.06);
        freqs.put("NO_SUGAR_0", 0.04);
        freqs.put("EXTRA_ESPRESSO", 0.03);
        freqs.put("HOT_CUP_SERVE", 0.02);

        HuffmanOutcome out = buildHuffmanCodec(freqs);
        double fixedBits = 3.0;
        double savingsPct = Math.round(((fixedBits - out.avgBitsPerSymbol()) / fixedBits) * 10000.0) / 100.0;

        List<HuffmanModifierCodecDto.CodewordEntry> table = new ArrayList<>();
        for (Map.Entry<String, Double> e : freqs.entrySet()) {
            String bits = out.codes().get(e.getKey());
            table.add(HuffmanModifierCodecDto.CodewordEntry.builder()
                    .modifierToken(e.getKey())
                    .probability(e.getValue())
                    .prefixBitCode(bits)
                    .bitLength(bits.length())
                    .build());
        }
        table.sort((a, b) -> Integer.compare(a.getBitLength(), b.getBitLength()));

        return HuffmanModifierCodecDto.builder()
                .algorithm("Huffman Greedy Binary Prefix Tree Compression")
                .shannonEntropyBitsPerSymbol(out.entropyBits())
                .huffmanAvgBitsPerSymbol(out.avgBitsPerSymbol())
                .fixed3BitBaseline(fixedBits)
                .compressionSavingsPercent(savingsPct)
                .codingRedundancyBits(round4(out.avgBitsPerSymbol() - out.entropyBits()))
                .codebook(table)
                .build();
    }
}
