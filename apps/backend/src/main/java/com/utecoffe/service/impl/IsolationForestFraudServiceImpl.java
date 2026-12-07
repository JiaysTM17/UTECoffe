package com.utecoffe.service.impl;

import com.utecoffe.dto.response.IsolationForestOrderDto;
import com.utecoffe.entity.Order;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.service.IsolationForestFraudService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Unsupervised Liu-Ting-Zhou Isolation Forest (iForest) Outlier Detector.
 *
 * Builds an ensemble of random subspace partitioning trees (iTrees) over order feature vectors
 * and scores each checkout by normalized average split depth:
 *   s(x, n) = 2^(-E[h(x)] / c(n))
 * where genuine extreme outliers isolate rapidly near tree roots (score -> 1.0).
 */
@Service
public class IsolationForestFraudServiceImpl implements IsolationForestFraudService {

    private static final double ANOMALY_THRESHOLD = 0.62;
    private static final double EULER_GAMMA = 0.5772156649;

    private final OrderRepository orderRepository;

    public IsolationForestFraudServiceImpl(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    private sealed interface INode permits InternalNode, ExternalNode {}
    private record InternalNode(int splitAttr, double splitVal, INode left, INode right) implements INode {}
    private record ExternalNode(int size) implements INode {}

    public static double harmonicC(int n) {
        if (n <= 1) return 1.0;
        if (n == 2) return 1.0;
        return 2.0 * (Math.log(n - 1.0) + EULER_GAMMA) - (2.0 * (n - 1.0) / n);
    }

    public static double[] scorePoints(double[][] points, int numTrees) {
        int n = points != null ? points.length : 0;
        if (n == 0) return new double[0];
        int dim = points[0].length;
        int trees = Math.max(10, Math.min(100, numTrees));
        int heightLimit = (int) Math.ceil(Math.log(Math.max(2, n)) / Math.log(2.0)) + 2;

        Random rng = new Random(2026L);
        List<INode> forest = new ArrayList<>(trees);
        for (int t = 0; t < trees; t++) {
            List<double[]> sample = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                sample.add(points[i]);
            }
            forest.add(buildTree(sample, 0, heightLimit, dim, rng));
        }

        double cn = harmonicC(Math.max(2, n));
        double[] scores = new double[n];
        for (int i = 0; i < n; i++) {
            double totalDepth = 0.0;
            for (INode tree : forest) {
                totalDepth += pathLength(points[i], tree, 0);
            }
            double avgDepth = totalDepth / trees;
            double score = Math.pow(2.0, -avgDepth / cn);
            scores[i] = Math.round(score * 10000.0) / 10000.0;
        }
        return scores;
    }

    private static INode buildTree(List<double[]> subset, int depth, int heightLimit, int dim, Random rng) {
        if (depth >= heightLimit || subset.size() <= 1) {
            return new ExternalNode(subset.size());
        }
        int attr = rng.nextInt(dim);
        double minV = Double.POSITIVE_INFINITY, maxV = Double.NEGATIVE_INFINITY;
        for (double[] pt : subset) {
            minV = Math.min(minV, pt[attr]);
            maxV = Math.max(maxV, pt[attr]);
        }
        if (maxV - minV <= 1e-9) {
            return new ExternalNode(subset.size());
        }
        double split = minV + rng.nextDouble() * (maxV - minV);
        List<double[]> left = new ArrayList<>();
        List<double[]> right = new ArrayList<>();
        for (double[] pt : subset) {
            if (pt[attr] < split) left.add(pt);
            else right.add(pt);
        }
        return new InternalNode(attr, split,
                buildTree(left, depth + 1, heightLimit, dim, rng),
                buildTree(right, depth + 1, heightLimit, dim, rng));
    }

    private static double pathLength(double[] x, INode node, int depth) {
        if (node instanceof ExternalNode ext) {
            return depth + (ext.size() > 1 ? harmonicC(ext.size()) : 0.0);
        }
        InternalNode in = (InternalNode) node;
        if (x[in.splitAttr()] < in.splitVal()) {
            return pathLength(x, in.left(), depth + 1);
        } else {
            return pathLength(x, in.right(), depth + 1);
        }
    }

    @Override
    public IsolationForestOrderDto detectCheckoutOutliers(int forestSize) {
        int trees = Math.max(15, Math.min(100, forestSize));
        List<Order> all = orderRepository.findAll();

        record CandidateRow(String code, double amount, double[] features) {}
        List<CandidateRow> rows = new ArrayList<>();

        if (all != null && all.size() >= 8) {
            int limit = Math.min(35, all.size());
            for (int i = 0; i < limit; i++) {
                Order o = all.get(i);
                double amt = o.getFinalAmount() != null ? o.getFinalAmount().doubleValue() : 45000.0;
                double disc = o.getDiscountAmount() != null ? o.getDiscountAmount().doubleValue() : 0.0;
                double sub = o.getSubtotal() != null ? Math.max(1000.0, o.getSubtotal().doubleValue()) : Math.max(1000.0, amt);
                double hr = o.getCreatedAt() != null ? o.getCreatedAt().getHour() : 10.0;
                double nightScore = (hr >= 23 || hr <= 4) ? 1.0 : 0.0;
                double anon = (o.getUser() == null) ? 1.0 : 0.0;
                rows.add(new CandidateRow(o.getOrderCode(), amt,
                        new double[]{amt / 100000.0, disc / sub, nightScore, anon}));
            }
        } else {
            rows = List.of(
                    new CandidateRow("ORD-NORM-01", 65000, new double[]{0.65, 0.05, 0.0, 0.0}),
                    new CandidateRow("ORD-NORM-02", 52000, new double[]{0.52, 0.00, 0.0, 0.0}),
                    new CandidateRow("ORD-NORM-03", 89000, new double[]{0.89, 0.10, 0.0, 0.0}),
                    new CandidateRow("ORD-NORM-04", 74000, new double[]{0.74, 0.00, 0.0, 0.0}),
                    new CandidateRow("ORD-NORM-05", 61000, new double[]{0.61, 0.05, 0.0, 0.0}),
                    new CandidateRow("ORD-NORM-06", 78000, new double[]{0.78, 0.08, 0.0, 0.0}),
                    new CandidateRow("ORD-NORM-07", 55000, new double[]{0.55, 0.00, 0.0, 1.0}),
                    new CandidateRow("ORD-NORM-08", 68000, new double[]{0.68, 0.05, 0.0, 0.0}),
                    new CandidateRow("ORD-ANOM-BULK99", 4950000, new double[]{49.5, 0.85, 1.0, 1.0})
            );
        }

        double[][] matrix = rows.stream().map(CandidateRow::features).toArray(double[][]::new);
        double[] scores = scorePoints(matrix, trees);
        double cn = harmonicC(Math.max(2, rows.size()));

        List<IsolationForestOrderDto.OrderIsolationScore> scoreDtos = new ArrayList<>();
        int flagged = 0;
        for (int i = 0; i < rows.size(); i++) {
            double s = scores[i];
            boolean outlier = s >= ANOMALY_THRESHOLD;
            if (outlier) flagged++;
            double approxDepth = Math.round((-Math.log(Math.max(1e-6, s)) / Math.log(2.0)) * cn * 100.0) / 100.0;
            scoreDtos.add(IsolationForestOrderDto.OrderIsolationScore.builder()
                    .orderCode(rows.get(i).code())
                    .finalAmountVnd(rows.get(i).amount())
                    .averagePathLength(approxDepth)
                    .anomalyScore01(s)
                    .verdict(outlier ? "ISOLATED_OUTLIER_REVIEW" : "NORMAL_CLUSTER")
                    .build());
        }
        scoreDtos.sort((a, b) -> Double.compare(b.getAnomalyScore01(), a.getAnomalyScore01()));

        return IsolationForestOrderDto.builder()
                .algorithm("Unsupervised Isolation Forest (Liu-Ting-Zhou Random Subspace Splitting)")
                .forestSizeTrees(trees)
                .sampleSizeN(rows.size())
                .evaluatedOrders(rows.size())
                .flaggedOutliers(flagged)
                .anomalyThreshold(ANOMALY_THRESHOLD)
                .scores(scoreDtos.size() > 10 ? scoreDtos.subList(0, 10) : scoreDtos)
                .build();
    }
}
