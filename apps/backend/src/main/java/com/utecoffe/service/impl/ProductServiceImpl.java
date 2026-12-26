package com.utecoffe.service.impl;

import com.utecoffe.entity.Category;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.CategoryRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Pattern DIACRITICS_PATTERN = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final int MAX_SEARCH_KEYWORD_LENGTH = 120;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Override
    @Transactional(readOnly = true)
    @org.springframework.cache.annotation.Cacheable(value = "catalog_products", key = "'available'", unless = "#result == null || #result.isEmpty()")
    public List<Product> getAllAvailable() {
        List<Product> list = productRepository.findAvailableWithCategory();
        if (list == null || list.isEmpty()) {
            list = productRepository.findByIsAvailableTrue();
        }
        return list != null ? list : Collections.emptyList();
    }

    @Override
    @Transactional(readOnly = true)
    @org.springframework.cache.annotation.Cacheable(value = "catalog_featured", key = "'featured'", unless = "#result == null || #result.isEmpty()")
    public List<Product> getFeaturedProducts() {
        List<Product> list = productRepository.findByIsFeaturedTrueAndIsAvailableTrue();
        return list != null ? list : Collections.emptyList();
    }

    @Override
    @Transactional(readOnly = true)
    @org.springframework.cache.annotation.Cacheable(value = "catalog_products_by_cat", key = "#categoryId", condition = "#categoryId != null && #categoryId > 0", unless = "#result == null || #result.isEmpty()")
    public List<Product> getProductsByCategory(Long categoryId) {
        if (categoryId == null || categoryId <= 0) {
            return Collections.emptyList();
        }
        List<Product> list = productRepository.findByCategoryIdAndIsAvailableTrue(categoryId);
        if (list == null || list.isEmpty()) {
            List<Product> all = getAllAvailable();
            if (all != null) {
                return all.stream()
                        .filter(p -> p != null && p.getCategory() != null && categoryId.equals(p.getCategory().getId()))
                        .toList();
            }
            return Collections.emptyList();
        }
        return list;
    }

    @Override
    @Transactional(readOnly = true)
    public Product findBySlugStrict(String slug) {
        if (slug == null || slug.trim().isEmpty()) {
            return null;
        }
        String clean = slug.trim().toLowerCase(Locale.ROOT);
        Optional<Product> opt = productRepository.findBySlug(clean);
        if (opt.isPresent()) return opt.get();

        String hyphenated = clean.replaceAll("\\s+", "-");
        opt = productRepository.findBySlug(hyphenated);
        if (opt.isPresent()) return opt.get();

        String unacc = removeAccents(hyphenated);
        return productRepository.findBySlug(unacc).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductBySlug(String slug) {
        if (slug == null || slug.trim().isEmpty()) {
            List<Product> available = getAllAvailable();
            return available.isEmpty() ? null : available.get(0);
        }

        String clean = slug.trim().toLowerCase(Locale.ROOT);

        // 1. Exact slug match
        Optional<Product> opt = productRepository.findBySlug(clean);
        if (opt.isPresent()) return opt.get();

        // 2. Hyphenated slug match (spaces to hyphens)
        String hyphenated = clean.replaceAll("\\s+", "-");
        opt = productRepository.findBySlug(hyphenated);
        if (opt.isPresent()) return opt.get();

        // 3. Unaccented hyphenated slug
        String unacc = removeAccents(hyphenated);
        opt = productRepository.findBySlug(unacc);
        if (opt.isPresent()) return opt.get();

        // 4. Fuzzy Levenshtein Search fallback
        List<Product> matches = search(clean.replace("-", " "));
        if (!matches.isEmpty()) {
            return matches.get(0);
        }

        // 5. Safe fallback to default product rather than throwing 500 error
        List<Product> available = getAllAvailable();
        return available.isEmpty() ? null : available.get(0);
    }

    @Override
    @Transactional(readOnly = true)
    public Product getProductById(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Ma san pham khong hop le");
        }
        return productRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("San pham khong ton tai voi id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    @org.springframework.cache.annotation.Cacheable(value = "catalog_categories", key = "'active'", unless = "#result == null || #result.isEmpty()")
    public List<Category> getAllCategories() {
        List<Category> list = categoryRepository.findByIsActiveTrueOrderByDisplayOrderAsc();
        return list != null ? list : Collections.emptyList();
    }

    /**
     * Advanced Multi-Tier Search:
     * 1. Exact SQL Substring Search (ProductRepository.searchProducts).
     * 2. Levenshtein Distance & Token Fuzzy Matching across title, description & normalized unaccented text.
     * 3. Sort by computed relevance / similarity score.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Product> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllAvailable();
        }

        String query = keyword.trim().toLowerCase(Locale.ROOT);
        if (query.length() > MAX_SEARCH_KEYWORD_LENGTH) {
            query = query.substring(0, MAX_SEARCH_KEYWORD_LENGTH);
        }
        String queryUnaccented = removeAccents(query);

        // 1. Initial SQL Search
        List<Product> exactMatches = productRepository.searchProducts(query);
        Set<Long> seenIds = exactMatches != null
                ? exactMatches.stream().filter(Objects::nonNull).map(Product::getId).filter(Objects::nonNull).collect(Collectors.toSet())
                : Collections.emptySet();

        // 2. Levenshtein Fuzzy Search across all available products
        List<Product> allProducts = getAllAvailable();
        List<ScoredProduct> scored = new ArrayList<>();

        for (Product p : allProducts) {
            if (p == null) continue;
            if (p.getId() != null && seenIds.contains(p.getId())) {
                scored.add(new ScoredProduct(p, 1.0)); // Perfect match
                continue;
            }

            String name = p.getName() != null ? p.getName().toLowerCase(Locale.ROOT) : "";
            String nameUnaccented = removeAccents(name);

            double maxScore = 0.0;

            // Direct similarity
            double simExact = computeSimilarity(query, name);
            double simUnacc = computeSimilarity(queryUnaccented, nameUnaccented);
            maxScore = Math.max(maxScore, Math.max(simExact, simUnacc));

            // Word token similarity
            if (!queryUnaccented.isEmpty()) {
                String[] tokens = nameUnaccented.split("\\s+");
                for (String token : tokens) {
                    if (token.isEmpty()) continue;
                    double tokenSim = computeSimilarity(queryUnaccented, token);
                    if (tokenSim > maxScore) maxScore = tokenSim;
                }

                // Substring check in unaccented text (only when queryUnaccented is non-empty)
                if (nameUnaccented.contains(queryUnaccented)) {
                    maxScore = Math.max(maxScore, 0.85);
                }
            }

            if (maxScore >= 0.45) {
                scored.add(new ScoredProduct(p, maxScore));
            }
        }

        // 3. Sort by score descending
        scored.sort((a, b) -> Double.compare(b.score, a.score));

        return scored.stream().map(sp -> sp.product).collect(Collectors.toList());
    }

    private static class ScoredProduct {
        final Product product;
        final double score;
        ScoredProduct(Product product, double score) {
            this.product = product;
            this.score = score;
        }
    }

    public static double computeSimilarity(String s1, String s2) {
        if (s1 == null || s2 == null) return 0.0;
        if (s1.equalsIgnoreCase(s2)) return 1.0;
        int maxLen = Math.max(s1.length(), s2.length());
        if (maxLen == 0) return 1.0;
        int dist = levenshteinDistance(s1, s2);
        return 1.0 - ((double) dist / maxLen);
    }

    public static int levenshteinDistance(String a, String b) {
        if (a == null && b == null) return 0;
        if (a == null) return b.length();
        if (b == null) return a.length();
        int[] costs = new int[b.length() + 1];
        for (int j = 0; j < costs.length; j++) costs[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            costs[0] = i;
            int nw = i - 1;
            for (int j = 1; j <= b.length(); j++) {
                int cj = Math.min(1 + Math.min(costs[j], costs[j - 1]),
                        a.charAt(i - 1) == b.charAt(j - 1) ? nw : nw + 1);
                nw = costs[j];
                costs[j] = cj;
            }
        }
        return costs[b.length()];
    }

    private static String removeAccents(String text) {
        if (text == null) return "";
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFD);
        return DIACRITICS_PATTERN.matcher(normalized).replaceAll("").replace('đ', 'd').replace('Đ', 'D');
    }
}
