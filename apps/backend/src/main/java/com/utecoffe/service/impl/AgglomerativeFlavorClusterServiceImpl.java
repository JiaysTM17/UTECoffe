package com.utecoffe.service.impl;

import com.utecoffe.dto.response.AgglomerativeClusterDto;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.AgglomerativeFlavorClusterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Bottom-Up Hierarchical Agglomerative Clustering with Ward's Minimum-Variance Linkage
 * over 5D Flavor Sensory Vectors [acidity, body, sweetness, bitterness, aroma].
 */
@Service
public class AgglomerativeFlavorClusterServiceImpl implements AgglomerativeFlavorClusterService {

    @Autowired(required = false)
    private ProductRepository productRepository;

    public record FlavorSample(String name, double[] vec) {}

    public record WardOutcome(
            List<AgglomerativeClusterDto.DendrogramMergeStep> merges,
            List<AgglomerativeClusterDto.ClusterGroup> groups,
            double silhouetteScore) {}

    private static class ClusterNode {
        String label;
        List<Integer> memberIndices = new ArrayList<>();
        double[] centroid;
    }

    public static WardOutcome clusterWard(List<FlavorSample> samples, int targetK) {
        int n = samples.size();
        int safeK = Math.max(1, Math.min(n, targetK));
        int dim = samples.get(0).vec().length;

        List<ClusterNode> active = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ClusterNode node = new ClusterNode();
            node.label = samples.get(i).name();
            node.memberIndices.add(i);
            node.centroid = Arrays.copyOf(samples.get(i).vec(), dim);
            active.add(node);
        }

        List<AgglomerativeClusterDto.DendrogramMergeStep> merges = new ArrayList<>();
        int step = 0;
        while (active.size() > safeK) {
            step++;
            int bestI = 0;
            int bestJ = 1;
            double bestDeltaSse = Double.POSITIVE_INFINITY;

            for (int i = 0; i < active.size(); i++) {
                for (int j = i + 1; j < active.size(); j++) {
                    double d = wardMergeCost(active.get(i), active.get(j));
                    if (d < bestDeltaSse) {
                        bestDeltaSse = d;
                        bestI = i;
                        bestJ = j;
                    }
                }
            }

            ClusterNode left = active.get(bestI);
            ClusterNode right = active.get(bestJ);

            int nL = left.memberIndices.size();
            int nR = right.memberIndices.size();
            double[] mergedCentroid = new double[dim];
            for (int d = 0; d < dim; d++) {
                mergedCentroid[d] = (nL * left.centroid[d] + nR * right.centroid[d]) / (nL + nR);
            }

            merges.add(AgglomerativeClusterDto.DendrogramMergeStep.builder()
                    .step(step)
                    .leftGroup(left.label)
                    .rightGroup(right.label)
                    .wardMergeDistance(round4(Math.sqrt(Math.max(0.0, bestDeltaSse))))
                    .mergedSize(nL + nR)
                    .build());

            ClusterNode merged = new ClusterNode();
            merged.label = "C" + step + "(" + nL + "+" + nR + ")";
            merged.memberIndices.addAll(left.memberIndices);
            merged.memberIndices.addAll(right.memberIndices);
            merged.centroid = mergedCentroid;

            active.remove(bestJ);
            active.remove(bestI);
            active.add(merged);
        }

        List<AgglomerativeClusterDto.ClusterGroup> groups = new ArrayList<>();
        int[] labels = new int[n];
        for (int c = 0; c < active.size(); c++) {
            ClusterNode node = active.get(c);
            List<String> names = new ArrayList<>();
            for (int idx : node.memberIndices) {
                labels[idx] = c;
                names.add(samples.get(idx).name());
            }
            groups.add(AgglomerativeClusterDto.ClusterGroup.builder()
                    .clusterId(c + 1)
                    .centroidLabel(describeDominantSensory(node.centroid))
                    .beverageNames(names)
                    .build());
        }

        double silhouette = computeSilhouette(samples, labels, active.size());
        return new WardOutcome(merges, groups, round4(silhouette));
    }

    private static double wardMergeCost(ClusterNode a, ClusterNode b) {
        double na = a.memberIndices.size();
        double nb = b.memberIndices.size();
        double sqDist = 0.0;
        for (int d = 0; d < a.centroid.length; d++) {
            double diff = a.centroid[d] - b.centroid[d];
            sqDist += diff * diff;
        }
        return ((na * nb) / (na + nb)) * sqDist;
    }

    private static double computeSilhouette(List<FlavorSample> samples, int[] labels, int k) {
        int n = samples.size();
        if (k <= 1 || k >= n) return 0.0;
        double sumS = 0.0;
        for (int i = 0; i < n; i++) {
            double sameDistSum = 0.0;
            int sameCount = 0;
            double[] otherDistSum = new double[k];
            int[] otherCount = new int[k];

            for (int j = 0; j < n; j++) {
                if (i == j) continue;
                double d = euclidean(samples.get(i).vec(), samples.get(j).vec());
                if (labels[i] == labels[j]) {
                    sameDistSum += d;
                    sameCount++;
                } else {
                    otherDistSum[labels[j]] += d;
                    otherCount[labels[j]]++;
                }
            }
            if (sameCount == 0) continue;
            double a = sameDistSum / sameCount;
            double b = Double.POSITIVE_INFINITY;
            for (int c = 0; c < k; c++) {
                if (c != labels[i] && otherCount[c] > 0) {
                    b = Math.min(b, otherDistSum[c] / otherCount[c]);
                }
            }
            double denom = Math.max(a, b);
            if (denom > 1e-9 && Double.isFinite(b)) {
                sumS += (b - a) / denom;
            }
        }
        return sumS / n;
    }

    private static double euclidean(double[] u, double[] v) {
        double s = 0.0;
        for (int i = 0; i < u.length; i++) {
            double d = u[i] - v[i];
            s += d * d;
        }
        return Math.sqrt(s);
    }

    private static String describeDominantSensory(double[] c) {
        String[] axes = {"Fruity-Acid", "Velvet-Body", "Honey-Sweet", "Roast-Bitter", "Floral-Aroma"};
        int best = 0;
        for (int i = 1; i < Math.min(axes.length, c.length); i++) {
            if (c[i] > c[best]) best = i;
        }
        return axes[best];
    }

    @Override
    public AgglomerativeClusterDto buildWardFlavorDendrogram(int targetClusters) {
        List<FlavorSample> samples = new ArrayList<>();
        if (productRepository != null) {
            List<Product> products = productRepository.findAvailableWithCategory();
            if (products != null) {
                for (Product p : products) {
                    if (p == null || p.getName() == null) continue;
                    samples.add(new FlavorSample(p.getName(), inferFlavorVector(p.getName())));
                    if (samples.size() >= 12) break;
                }
            }
        }
        if (samples.size() < 4) {
            samples = List.of(
                    new FlavorSample("Kenya Pour-Over V60", new double[]{4.8, 2.5, 3.2, 1.4, 4.9}),
                    new FlavorSample("Ethiopia Geisha Handbrew", new double[]{4.7, 2.4, 3.6, 1.2, 5.0}),
                    new FlavorSample("Oolong Peach Artisan Tea", new double[]{3.9, 2.2, 4.5, 1.3, 4.6}),
                    new FlavorSample("Bac Xiu Saigon", new double[]{1.2, 4.6, 4.8, 2.1, 3.5}),
                    new FlavorSample("Classic Caramel Macchiato", new double[]{1.5, 4.4, 4.7, 2.4, 3.6}),
                    new FlavorSample("Double Espresso Robusta Blend", new double[]{1.8, 4.7, 1.5, 4.8, 3.8}),
                    new FlavorSample("Phin Sua Da Dark Roast", new double[]{1.1, 4.8, 3.2, 4.6, 3.9})
            );
        }

        int k = Math.max(2, Math.min(samples.size(), targetClusters > 0 ? targetClusters : 3));
        WardOutcome out = clusterWard(samples, k);

        return AgglomerativeClusterDto.builder()
                .algorithm("Hierarchical Agglomerative Clustering (Ward's Minimum Variance)")
                .totalProductsAnalyzed(samples.size())
                .targetClusterCount(k)
                .averageSilhouetteScore(out.silhouetteScore())
                .mergeHistory(out.merges())
                .clusters(out.groups())
                .build();
    }

    private static double[] inferFlavorVector(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.contains("trà") || lower.contains("tra") || lower.contains("tea") || lower.contains("oolong") || lower.contains("matcha")) {
            return new double[]{3.8, 2.4, 4.4, 1.6, 4.7};
        }
        if (lower.contains("espresso") || lower.contains("phin") || lower.contains("đen") || lower.contains("americano")) {
            return new double[]{1.6, 4.5, 1.8, 4.6, 4.0};
        }
        if (lower.contains("latte") || lower.contains("sữa") || lower.contains("macchiato") || lower.contains("bạc xỉu")) {
            return new double[]{1.3, 4.4, 4.6, 2.2, 3.6};
        }
        return new double[]{4.5, 2.6, 3.3, 1.5, 4.8};
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }
}
