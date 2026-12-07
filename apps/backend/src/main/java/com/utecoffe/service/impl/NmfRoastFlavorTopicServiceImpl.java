package com.utecoffe.service.impl;

import com.utecoffe.dto.response.NmfFlavorTopicDto;
import com.utecoffe.entity.Product;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.service.NmfRoastFlavorTopicService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Lee & Seung Multiplicative Updates Non-Negative Matrix Factorization (NMF)
 * for Additive Parts-Based Coffee & Tea Flavor Topic Decomposition.
 *
 * Factorizes V (m products x 6 sensory dimensions) ≈ W (m x k) * H (k x 6)
 * maintaining strict W >= 0, H >= 0 under Frobenius objective ||V - WH||_F.
 */
@Service
public class NmfRoastFlavorTopicServiceImpl implements NmfRoastFlavorTopicService {

    private static final List<String> AXES = List.of(
            "Sweetness", "Acidity", "Bitterness", "Body", "FloralAroma", "Creaminess");
    private static final int ITERATIONS = 160;
    private static final double EPS = 1e-9;

    private final ProductRepository productRepository;

    public NmfRoastFlavorTopicServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public record NmfFactorization(double[][] w, double[][] h, double frobeniusError, double vNorm) {}

    /**
     * Executes deterministic seeded Lee-Seung NMF multiplicative updates.
     */
    public static NmfFactorization factorizeNonNegative(double[][] v, int kTopics, int iterations) {
        int m = v.length;
        int n = m > 0 ? v[0].length : 0;
        int k = Math.max(1, Math.min(kTopics, Math.min(m, n)));
        if (m == 0 || n == 0) {
            return new NmfFactorization(new double[0][0], new double[0][0], 0.0, 0.0);
        }

        double[][] w = new double[m][k];
        double[][] h = new double[k][n];
        Random rng = new Random(42L);
        for (int i = 0; i < m; i++) {
            for (int c = 0; c < k; c++) {
                w[i][c] = 0.25 + 0.5 * rng.nextDouble();
            }
        }
        for (int c = 0; c < k; c++) {
            for (int j = 0; j < n; j++) {
                h[c][j] = 0.25 + 0.5 * rng.nextDouble();
            }
        }

        for (int iter = 0; iter < iterations; iter++) {
            // Update H: H <- H * (W^T V) / (W^T W H + eps)
            double[][] wtV = matMulTransposeA(w, v);       // k x n
            double[][] wtW = matMulTransposeA(w, w);       // k x k
            double[][] wtWH = matMul(wtW, h);              // k x n
            for (int c = 0; c < k; c++) {
                for (int j = 0; j < n; j++) {
                    h[c][j] = Math.max(EPS, h[c][j] * (wtV[c][j] / (wtWH[c][j] + EPS)));
                }
            }

            // Update W: W <- W * (V H^T) / (W H H^T + eps)
            double[][] vHt = matMulTransposeB(v, h);       // m x k
            double[][] hHt = matMulTransposeB(h, h);       // k x k
            double[][] wHHt = matMul(w, hHt);              // m x k
            for (int i = 0; i < m; i++) {
                for (int c = 0; c < k; c++) {
                    w[i][c] = Math.max(EPS, w[i][c] * (vHt[i][c] / (wHHt[i][c] + EPS)));
                }
            }
        }

        double[][] recon = matMul(w, h);
        double errSq = 0.0;
        double vSq = 0.0;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                double diff = v[i][j] - recon[i][j];
                errSq += diff * diff;
                vSq += v[i][j] * v[i][j];
            }
        }
        return new NmfFactorization(w, h, Math.sqrt(errSq), Math.sqrt(vSq));
    }

    private static double[][] matMul(double[][] a, double[][] b) {
        int r = a.length, inner = b.length, c = b[0].length;
        double[][] out = new double[r][c];
        for (int i = 0; i < r; i++) {
            for (int l = 0; l < inner; l++) {
                double aik = a[i][l];
                for (int j = 0; j < c; j++) {
                    out[i][j] += aik * b[l][j];
                }
            }
        }
        return out;
    }

    private static double[][] matMulTransposeA(double[][] a, double[][] b) {
        int r = a[0].length, inner = a.length, c = b[0].length;
        double[][] out = new double[r][c];
        for (int i = 0; i < r; i++) {
            for (int l = 0; l < inner; l++) {
                double ali = a[l][i];
                for (int j = 0; j < c; j++) {
                    out[i][j] += ali * b[l][j];
                }
            }
        }
        return out;
    }

    private static double[][] matMulTransposeB(double[][] a, double[][] b) {
        int r = a.length, inner = b[0].length, c = b.length;
        double[][] out = new double[r][c];
        for (int i = 0; i < r; i++) {
            for (int j = 0; j < c; j++) {
                double sum = 0.0;
                for (int l = 0; l < inner; l++) {
                    sum += a[i][l] * b[j][l];
                }
                out[i][j] = sum;
            }
        }
        return out;
    }

    @Override
    public NmfFlavorTopicDto extractNmfFlavorTopics(int kTopics) {
        List<Product> products = productRepository.findByIsAvailableTrue();
        if (products == null || products.isEmpty()) {
            products = List.of(
                    Product.builder().id(1L).name("Cà Phê Đen Đá").description("Đậm đắng rang vừa truyền thống").build(),
                    Product.builder().id(2L).name("Bạc Xỉu Sài Gòn").description("Béo ngậy sữa đặc ngọt dịu").build(),
                    Product.builder().id(3L).name("Cold Brew Cam Sả").description("Chua thanh hương hoa quả nhiệt đới").build(),
                    Product.builder().id(4L).name("Caramel Macchiato").description("Sữa tươi bọt mịn sốt caramel").build(),
                    Product.builder().id(5L).name("Trà Ô Long Vải Nhài").description("Hương trà nhài thanh mát ngọt nhẹ").build(),
                    Product.builder().id(6L).name("Espresso Robusta Double").description("Body dày vị đắng cacao").build()
            );
        }

        int m = Math.min(products.size(), 24);
        List<Product> slice = products.subList(0, m);
        double[][] v = new double[m][AXES.size()];
        for (int i = 0; i < m; i++) {
            v[i] = encodeSensoryVector(slice.get(i));
        }

        int k = Math.max(2, Math.min(4, kTopics));
        NmfFactorization nmf = factorizeNonNegative(v, k, ITERATIONS);
        int actualK = nmf.h().length;

        List<NmfFlavorTopicDto.FlavorTopicBasis> topicList = new ArrayList<>();
        List<String> topicNames = new ArrayList<>();
        for (int c = 0; c < actualK; c++) {
            double[] row = nmf.h()[c];
            List<Integer> topIdx = new ArrayList<>();
            for (int j = 0; j < row.length; j++) topIdx.add(j);
            topIdx.sort((a, b) -> Double.compare(row[b], row[a]));

            List<String> domAxes = List.of(AXES.get(topIdx.get(0)), AXES.get(topIdx.get(1)));
            String label = deriveTopicLabel(domAxes);
            topicNames.add(label);

            List<Double> weights = new ArrayList<>();
            for (double val : row) {
                weights.add(Math.round(val * 1000.0) / 1000.0);
            }
            topicList.add(NmfFlavorTopicDto.FlavorTopicBasis.builder()
                    .topicIndex(c)
                    .topicLabel(label)
                    .dominantAxes(domAxes)
                    .sensoryWeights(weights)
                    .build());
        }

        List<NmfFlavorTopicDto.ProductTopicAssignment> assignments = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            double[] act = nmf.w()[i];
            int bestC = 0;
            double bestVal = act[0];
            List<Double> actList = new ArrayList<>();
            for (int c = 0; c < act.length; c++) {
                actList.add(Math.round(act[c] * 1000.0) / 1000.0);
                if (act[c] > bestVal) {
                    bestVal = act[c];
                    bestC = c;
                }
            }
            assignments.add(NmfFlavorTopicDto.ProductTopicAssignment.builder()
                    .productId(slice.get(i).getId())
                    .productName(slice.get(i).getName())
                    .dominantTopicIndex(bestC)
                    .dominantTopicLabel(topicNames.get(bestC))
                    .dominantLoad(Math.round(bestVal * 1000.0) / 1000.0)
                    .topicActivations(actList)
                    .build());
        }

        double explained = nmf.vNorm() > 0
                ? Math.max(0.0, Math.min(1.0, 1.0 - (nmf.frobeniusError() * nmf.frobeniusError()) / (nmf.vNorm() * nmf.vNorm())))
                : 1.0;

        return NmfFlavorTopicDto.builder()
                .algorithm("Lee & Seung Multiplicative Updates Non-Negative Matrix Factorization (NMF)")
                .productsAnalyzed(m)
                .latentTopics(actualK)
                .iterationsRun(ITERATIONS)
                .frobeniusReconstructionError(Math.round(nmf.frobeniusError() * 1000.0) / 1000.0)
                .varianceExplainedProxy(Math.round(explained * 10000.0) / 10000.0)
                .topics(topicList)
                .productEmbeddings(assignments)
                .build();
    }

    private double[] encodeSensoryVector(Product p) {
        String text = ((p.getName() != null ? p.getName() : "") + " "
                + (p.getDescription() != null ? p.getDescription() : "") + " "
                + (p.getCategory() != null && p.getCategory().getName() != null ? p.getCategory().getName() : ""))
                .toLowerCase();

        double sweet = 0.25, acid = 0.15, bitter = 0.25, body = 0.35, floral = 0.20, cream = 0.20;
        if (text.contains("espresso") || text.contains("đen") || text.contains("robusta") || text.contains("americano")) {
            bitter += 0.65;
            body += 0.55;
            acid += 0.15;
        }
        if (text.contains("bạc xỉu") || text.contains("latte") || text.contains("sữa") || text.contains("caramel") || text.contains("macchiato") || text.contains("kem")) {
            cream += 0.70;
            sweet += 0.55;
            body += 0.30;
        }
        if (text.contains("cold brew") || text.contains("arabica") || text.contains("cam") || text.contains("trà") || text.contains("vải") || text.contains("nhài") || text.contains("đào")) {
            floral += 0.65;
            acid += 0.55;
            sweet += 0.35;
        }
        if (text.contains("matcha") || text.contains("cacao") || text.contains("chocolate")) {
            bitter += 0.35;
            cream += 0.45;
            body += 0.40;
        }
        return new double[]{sweet, acid, bitter, body, floral, cream};
    }

    private String deriveTopicLabel(List<String> domAxes) {
        String joined = String.join("+", domAxes);
        if (joined.contains("Bitterness") || joined.contains("Body")) {
            return "Bold Roasted Espresso Core";
        }
        if (joined.contains("FloralAroma") || joined.contains("Acidity")) {
            return "Bright Botanical & Citrus Infusion";
        }
        return "Velvety Sweet Milk Signature";
    }
}
