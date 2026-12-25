package com.utecoffe.service.impl;

import com.utecoffe.dto.response.FuzzySearchResultDto;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.FuzzySearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Multi-Signal Vietnamese Typo-Tolerant Menu Search Engine:
 *  1. Vietnamese Telex / VNI & Phonetic Alias Normalizer ("kafe"->"ca phe", "bac siu"->"bac xiu", raw Telex "caafn"->"can")
 *  2. BM25F Multi-Field Lexical Scoring (Title weight 3.0, Category 1.8, Description 1.0, k1=1.2, b=0.75)
 *  3. Jaro-Winkler Prefix-Weighted String Similarity + Optimal String Alignment (Damerau-Levenshtein)
 *  4. Character Bigram Jaccard Similarity
 */
@Service
public class FuzzySearchServiceImpl implements FuzzySearchService {

    private static final Logger log = LoggerFactory.getLogger(FuzzySearchServiceImpl.class);
    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final double BM25_K1 = 1.2;
    private static final double BM25_B = 0.75;

    private final ProductRepository productRepository;

    @Autowired
    public FuzzySearchServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public List<FuzzySearchResultDto> fuzzySearch(String query, double threshold, int limit) {
        if (query == null || query.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String normalizedQuery = normalizeVietnamesePhonetics(query.trim());
        if (normalizedQuery.isEmpty()) {
            return Collections.emptyList();
        }
        String[] queryTokens = normalizedQuery.split("\\s+");
        Set<String> queryNGrams = generateNGrams(normalizedQuery, 2);

        List<Product> allProducts = productRepository.findAvailableWithCategory();
        if (allProducts == null || allProducts.isEmpty()) {
            allProducts = productRepository.findAll();
        }
        if (allProducts == null || allProducts.isEmpty()) {
            return Collections.emptyList();
        }

        // Filter out explicitly unavailable products so customers only see orderable items
        List<Product> activeProducts = allProducts.stream()
                .filter(p -> p != null && !Boolean.FALSE.equals(p.getIsAvailable()))
                .toList();
        if (activeProducts.isEmpty()) {
            return Collections.emptyList();
        }

        // Precompute document token statistics for BM25F
        int docCount = activeProducts.size();
        Map<String, Integer> docFreq = new HashMap<>();
        List<List<String>> docNameTokens = new ArrayList<>(docCount);
        List<List<String>> docCatTokens = new ArrayList<>(docCount);
        List<List<String>> docDescTokens = new ArrayList<>(docCount);
        double totalWeightedLen = 0.0;

        for (Product p : activeProducts) {
            List<String> nToks = tokenize(normalizeVietnamesePhonetics(p.getName()));
            List<String> cToks = tokenize(normalizeVietnamesePhonetics(p.getCategory() != null ? p.getCategory().getName() : ""));
            List<String> dToks = tokenize(normalizeVietnamesePhonetics(p.getDescription()));
            docNameTokens.add(nToks);
            docCatTokens.add(cToks);
            docDescTokens.add(dToks);

            totalWeightedLen += (3.0 * nToks.size()) + (1.8 * cToks.size()) + (1.0 * dToks.size());

            Set<String> uniqueTerms = new HashSet<>(nToks);
            uniqueTerms.addAll(cToks);
            uniqueTerms.addAll(dToks);
            for (String term : uniqueTerms) {
                docFreq.merge(term, 1, Integer::sum);
            }
        }
        double avgWeightedDocLen = Math.max(1.0, totalWeightedLen / docCount);

        List<FuzzySearchResultDto> matches = new ArrayList<>();
        double maxRawBm25 = 1e-6;
        double[] rawBm25Scores = new double[docCount];

        for (int idx = 0; idx < docCount; idx++) {
            double docLen = (3.0 * docNameTokens.get(idx).size())
                    + (1.8 * docCatTokens.get(idx).size())
                    + (1.0 * docDescTokens.get(idx).size());
            double bm25 = 0.0;
            for (String qTok : queryTokens) {
                double tfWeighted = (3.0 * countExactOrPrefix(docNameTokens.get(idx), qTok))
                        + (1.8 * countExactOrPrefix(docCatTokens.get(idx), qTok))
                        + (1.0 * countExactOrPrefix(docDescTokens.get(idx), qTok));
                if (tfWeighted <= 0) continue;
                int df = docFreq.getOrDefault(qTok, 1);
                double idf = Math.log(1.0 + (docCount - df + 0.5) / (df + 0.5));
                double normTf = (tfWeighted * (BM25_K1 + 1.0))
                        / (tfWeighted + BM25_K1 * (1.0 - BM25_B + BM25_B * (docLen / avgWeightedDocLen)));
                bm25 += idf * normTf;
            }
            rawBm25Scores[idx] = bm25;
            if (bm25 > maxRawBm25) {
                maxRawBm25 = bm25;
            }
        }

        for (int idx = 0; idx < docCount; idx++) {
            Product product = activeProducts.get(idx);
            String rawCategory = product.getCategory() != null ? product.getCategory().getName() : "";
            String normalizedName = normalizeVietnamesePhonetics(product.getName());
            String normalizedCategory = normalizeVietnamesePhonetics(rawCategory);

            double exactScore = 0.0;
            if (normalizedName.equals(normalizedQuery)) {
                exactScore = 1.0;
            } else if (normalizedName.startsWith(normalizedQuery)) {
                exactScore = 0.94;
            } else if (normalizedName.contains(normalizedQuery)) {
                exactScore = 0.88;
            } else if (normalizedCategory.contains(normalizedQuery)) {
                exactScore = 0.76;
            }

            int distance = calculateDamerauLevenshtein(normalizedQuery, normalizedName);
            int maxLen = Math.max(normalizedQuery.length(), normalizedName.length());
            double levenshteinSim = maxLen > 0 ? Math.max(0.0, 1.0 - (double) distance / maxLen) : 0.0;

            double jaroWinkler = calculateJaroWinkler(normalizedQuery, normalizedName);

            List<String> nameTokens = docNameTokens.get(idx);
            // Multi-token alignment: average best token match across query tokens
            double tokenMatchSum = 0.0;
            for (String qt : queryTokens) {
                double bestTokSim = 0.0;
                for (String nt : nameTokens) {
                    int td = calculateDamerauLevenshtein(qt, nt);
                    int tm = Math.max(qt.length(), nt.length());
                    double ts = tm > 0 ? (1.0 - (double) td / tm) : 0.0;
                    double jw = calculateJaroWinkler(qt, nt);
                    bestTokSim = Math.max(bestTokSim, Math.max(ts, jw * 0.96));
                    if (queryTokens.length == 1 && ts > levenshteinSim) {
                        levenshteinSim = ts;
                        distance = td;
                    }
                }
                tokenMatchSum += bestTokSim;
            }
            double multiTokenSim = queryTokens.length > 0 ? (tokenMatchSum / queryTokens.length) : 0.0;

            Set<String> nameNGrams = generateNGrams(normalizedName, 2);
            double jaccard = calculateJaccard(queryNGrams, nameNGrams);
            double bm25Normalized = maxRawBm25 > 1e-5 ? (rawBm25Scores[idx] / maxRawBm25) : 0.0;

            double blendedFuzzy = (0.30 * Math.max(levenshteinSim, multiTokenSim))
                    + (0.25 * jaroWinkler)
                    + (0.25 * bm25Normalized)
                    + (0.20 * jaccard);

            double finalScore = exactScore > 0 ? Math.max(exactScore, blendedFuzzy) : Math.max(blendedFuzzy, (0.65 * levenshteinSim) + (0.35 * jaccard));
            if (Boolean.TRUE.equals(product.getIsFeatured()) && finalScore >= threshold) {
                finalScore = Math.min(1.0, finalScore + 0.02);
            }
            finalScore = Math.round(finalScore * 1000.0) / 1000.0;

            if (finalScore >= threshold) {
                String highlight = (exactScore >= 0.85) ? "Khớp chính xác / Chuỗi con BM25F"
                        : (distance <= 2 ? "Khớp gần đúng Damerau-Levenshtein (sai lệch " + distance + " ký tự)"
                        : "Khớp ngữ âm Jaro-Winkler & BM25F (" + Math.round(finalScore * 100) + "%)");

                matches.add(FuzzySearchResultDto.builder()
                        .productId(product.getId())
                        .productName(product.getName())
                        .productSlug(product.getSlug())
                        .productImageUrl(product.getImageUrl())
                        .price(product.getBasePrice())
                        .categoryName(rawCategory)
                        .description(product.getDescription())
                        .matchScore(finalScore)
                        .editDistance(distance)
                        .jaccardSimilarity(Math.round(jaccard * 1000.0) / 1000.0)
                        .matchHighlight(highlight)
                        .product(product)
                        .build());
            }
        }

        return matches.stream()
                .sorted(Comparator.comparingDouble(FuzzySearchResultDto::getMatchScore).reversed())
                .limit(Math.max(1, limit))
                .collect(Collectors.toList());
    }

    /**
     * Normalizes Vietnamese accents, Telex raw keystrokes ("aa"->"a", "dd"->"d", "ow"->"o", "uw"->"u"),
     * and common F&B phonetic aliases ("kafe"/"caphe"->"ca phe", "bac siu"->"bac xiu", "pourover"->"pour over").
     */
    public static String normalizeVietnamesePhonetics(String input) {
        if (input == null) return "";
        String nfd = Normalizer.normalize(input.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        String stripped = DIACRITICS_PATTERN.matcher(nfd).replaceAll("")
                .replace('đ', 'd')
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        // Normalize common F&B compound/phonetic variants
        stripped = stripped
                .replace("kafe", "ca phe")
                .replace("cafe", "ca phe")
                .replace("caphe", "ca phe")
                .replace("coffee", "ca phe")
                .replace("bac siu", "bac xiu")
                .replace("pourover", "pour over")
                .replace("coldbrew", "cold brew")
                .replace("o long", "oolong");

        // Collapse accidental uncommitted Vietnamese Telex vowel/consonant doubles at word level
        String[] words = stripped.split("\\s+");
        StringBuilder out = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            String cleanWord = w;
            if (!cleanWord.equals("oolong") && !cleanWord.equals("espresso") && !cleanWord.equals("cappuccino") && !cleanWord.equals("mousse")) {
                cleanWord = cleanWord
                        .replace("dd", "d")
                        .replace("aa", "a")
                        .replace("ee", "e")
                        .replace("oo", "o")
                        .replace("ow", "o")
                        .replace("uw", "u")
                        .replace("aw", "a");
                // Strip trailing Telex tone key (s/f/r/x/j) when immediately following a collapsed Telex vowel
                if (cleanWord.length() >= 4 && !w.equals(cleanWord) && "sfrxj".indexOf(cleanWord.charAt(cleanWord.length() - 1)) >= 0) {
                    cleanWord = cleanWord.substring(0, cleanWord.length() - 1);
                }
            }
            if (!out.isEmpty()) out.append(' ');
            out.append(cleanWord);
        }
        return out.toString();
    }

    /** Jaro-Winkler similarity boosting shared 4-character prefix (p = 0.1). */
    public static double calculateJaroWinkler(String s1, String s2) {
        if (s1 == null || s2 == null) return 0.0;
        if (s1.equals(s2)) return 1.0;
        int len1 = s1.length(), len2 = s2.length();
        if (len1 == 0 || len2 == 0) return 0.0;

        int matchDist = Math.max(0, Math.max(len1, len2) / 2 - 1);
        boolean[] s1Matches = new boolean[len1];
        boolean[] s2Matches = new boolean[len2];

        int matches = 0;
        for (int i = 0; i < len1; i++) {
            int start = Math.max(0, i - matchDist);
            int end = Math.min(i + matchDist + 1, len2);
            for (int j = start; j < end; j++) {
                if (!s2Matches[j] && s1.charAt(i) == s2.charAt(j)) {
                    s1Matches[i] = true;
                    s2Matches[j] = true;
                    matches++;
                    break;
                }
            }
        }
        if (matches == 0) return 0.0;

        int t = 0, k = 0;
        for (int i = 0; i < len1; i++) {
            if (!s1Matches[i]) continue;
            while (!s2Matches[k]) k++;
            if (s1.charAt(i) != s2.charAt(k)) t++;
            k++;
        }

        double m = matches;
        double jaro = ((m / len1) + (m / len2) + ((m - t / 2.0) / m)) / 3.0;

        int prefix = 0;
        int maxPrefix = Math.min(4, Math.min(len1, len2));
        while (prefix < maxPrefix && s1.charAt(prefix) == s2.charAt(prefix)) {
            prefix++;
        }
        return jaro + (prefix * 0.1 * (1.0 - jaro));
    }

    public static int calculateDamerauLevenshtein(String s1, String s2) {
        int len1 = s1.length();
        int len2 = s2.length();
        int[][] d = new int[len1 + 1][len2 + 1];

        for (int i = 0; i <= len1; i++) d[i][0] = i;
        for (int j = 0; j <= len2; j++) d[0][j] = j;

        for (int i = 1; i <= len1; i++) {
            for (int j = 1; j <= len2; j++) {
                int cost = (s1.charAt(i - 1) == s2.charAt(j - 1)) ? 0 : 1;
                d[i][j] = Math.min(d[i - 1][j] + 1, Math.min(d[i][j - 1] + 1, d[i - 1][j - 1] + cost));

                if (i > 1 && j > 1
                        && s1.charAt(i - 1) == s2.charAt(j - 2)
                        && s1.charAt(i - 2) == s2.charAt(j - 1)) {
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + cost);
                }
            }
        }
        return d[len1][len2];
    }

    private static List<String> tokenize(String normalized) {
        if (normalized == null || normalized.isBlank()) return Collections.emptyList();
        return Arrays.asList(normalized.split("\\s+"));
    }

    private static double countExactOrPrefix(List<String> docTokens, String queryToken) {
        double count = 0.0;
        for (String dt : docTokens) {
            if (dt.equals(queryToken)) {
                count += 1.0;
            } else if (queryToken.length() >= 2 && dt.startsWith(queryToken)) {
                count += 0.65;
            }
        }
        return count;
    }

    private static Set<String> generateNGrams(String str, int n) {
        Set<String> nGrams = new HashSet<>();
        if (str == null || str.length() < n) {
            if (str != null && !str.isEmpty()) nGrams.add(str);
            return nGrams;
        }
        for (int i = 0; i <= str.length() - n; i++) {
            nGrams.add(str.substring(i, i + n));
        }
        return nGrams;
    }

    private static double calculateJaccard(Set<String> set1, Set<String> set2) {
        if (set1.isEmpty() && set2.isEmpty()) return 1.0;
        if (set1.isEmpty() || set2.isEmpty()) return 0.0;

        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);

        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);

        return (double) intersection.size() / union.size();
    }
}
