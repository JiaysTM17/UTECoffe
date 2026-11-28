package com.utecoffe.service.impl;

import com.utecoffe.dto.response.FraudRingGraphReportDto;
import com.utecoffe.entity.AuditLog;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.User;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.AuditLogRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.service.GraphFraudRingDetectionService;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;

/**
 * Graph-Theoretic Multi-Account Collusion, Voucher-Farming & Fake-COD Ring Detector.
 *
 * 1. Shared-Attribute Entity Graph Construction:
 *    Creates weighted undirected edges between distinct accounts/orders sharing:
 *      - Normalized recipientPhone (weight 1.0),
 *      - Fuzzy deliveryAddress token Jaccard similarity >= 0.72 (weight = Jaccard),
 *      - Shared client IP address in AuditLog (weight 0.80).
 * 2. Path-Compressed Disjoint-Set Union (Union-Find) Connected Component Extraction:
 *    Isolates multi-actor collusion rings and computes cluster graph density 2|E| / (|V|(|V|-1)).
 * 3. Personalized PageRank (Power Iteration Guilt-by-Association):
 *    r^{(k+1)} = (1 - d) * s + d * W^T * r^{(k)}  (damping d = 0.85, L1 tolerance 1e-7),
 *    propagating intrinsic anomaly risk (cancelled COD bursts, repeated welcome-voucher abuse)
 *    across linked accomplice accounts.
 */
@Service
public class GraphFraudRingDetectionServiceImpl implements GraphFraudRingDetectionService {

    private static final double DAMPING_FACTOR = 0.85;
    private static final double L1_CONVERGENCE_TOL = 1e-7;
    private static final int MAX_POWER_ITERATIONS = 120;

    private final OrderRepository orderRepository;
    private final AuditLogRepository auditLogRepository;

    public GraphFraudRingDetectionServiceImpl(OrderRepository orderRepository,
                                              AuditLogRepository auditLogRepository) {
        this.orderRepository = orderRepository;
        this.auditLogRepository = auditLogRepository;
    }

    public record PageRankResult(double[] scores, int iterations, boolean converged) {}

    /**
     * Computes Personalized PageRank on weighted adjacency matrix adj[n][n] with non-negative seed vector.
     */
    public static PageRankResult computePersonalizedPageRank(double[][] adj, double[] seedRisk, double damping) {
        int n = adj.length;
        if (n == 0) {
            return new PageRankResult(new double[0], 0, true);
        }
        double[] teleport = new double[n];
        double seedSum = 0.0;
        for (double v : seedRisk) seedSum += Math.max(0.0, v);
        if (seedSum > 1e-12) {
            for (int i = 0; i < n; i++) teleport[i] = Math.max(0.0, seedRisk[i]) / seedSum;
        } else {
            Arrays.fill(teleport, 1.0 / n);
        }

        double[] rowSum = new double[n];
        for (int i = 0; i < n; i++) {
            double s = 0.0;
            for (int j = 0; j < n; j++) s += Math.max(0.0, adj[i][j]);
            rowSum[i] = s;
        }

        double[] r = Arrays.copyOf(teleport, n);
        double[] next = new double[n];
        boolean converged = false;
        int iter = 0;

        while (iter < MAX_POWER_ITERATIONS) {
            iter++;
            // Dangling node mass redistributes along teleportation vector
            double danglingMass = 0.0;
            for (int i = 0; i < n; i++) {
                if (rowSum[i] <= 1e-12) danglingMass += r[i];
            }

            for (int j = 0; j < n; j++) {
                next[j] = (1.0 - damping) * teleport[j] + damping * danglingMass * teleport[j];
            }

            for (int i = 0; i < n; i++) {
                if (rowSum[i] > 1e-12) {
                    double factor = damping * r[i] / rowSum[i];
                    for (int j = 0; j < n; j++) {
                        if (adj[i][j] > 0.0) {
                            next[j] += factor * adj[i][j];
                        }
                    }
                }
            }

            double diff = 0.0;
            for (int i = 0; i < n; i++) {
                diff += Math.abs(next[i] - r[i]);
                r[i] = next[i];
            }
            if (diff < L1_CONVERGENCE_TOL) {
                converged = true;
                break;
            }
        }
        return new PageRankResult(r, iter, converged);
    }

    /**
     * Computes Vietnamese-normalized token Jaccard similarity J(A, B) = |A cap B| / |A cup B|.
     */
    public static double computeAddressJaccardSimilarity(String addrA, String addrB) {
        Set<String> tokensA = tokenizeAddress(addrA);
        Set<String> tokensB = tokenizeAddress(addrB);
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0;
        int inter = 0;
        for (String t : tokensA) {
            if (tokensB.contains(t)) inter++;
        }
        int union = tokensA.size() + tokensB.size() - inter;
        return union > 0 ? (double) inter / union : 0.0;
    }

    private static final Set<String> ADDRESS_STOPWORDS = Set.of(
            "so", "duong", "phuong", "quan", "tp", "hcm", "tphcm", "thanh", "pho", "p", "q", "vn"
    );

    private static Set<String> tokenizeAddress(String raw) {
        if (raw == null || raw.isBlank()) return Set.of();
        String norm = Normalizer.normalize(raw.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replaceAll("[^a-z0-9\\s]", " ")
                .trim();
        if (norm.isEmpty()) return Set.of();
        Set<String> out = new LinkedHashSet<>();
        for (String tok : norm.split("\\s+")) {
            if (tok.isEmpty() || ADDRESS_STOPWORDS.contains(tok)) continue;
            if (tok.matches("^\\d+$")) {
                tok = tok.replaceFirst("^0+(?!$)", "");
            }
            out.add(tok);
        }
        return out;
    }

    private static class ActorNode {
        final String nodeId;
        final String nodeType;
        final String label;
        final Set<String> phones = new LinkedHashSet<>();
        final List<String> addresses = new ArrayList<>();
        final Set<String> ips = new LinkedHashSet<>();
        int totalOrders = 0;
        int cancelledOrders = 0;
        int welcomeVoucherUses = 0;

        ActorNode(String nodeId, String nodeType, String label) {
            this.nodeId = nodeId;
            this.nodeType = nodeType;
            this.label = label;
        }
    }

    @Override
    public FraudRingGraphReportDto detectCollusionFraudRings(int maxOrdersWindow) {
        int limit = Math.max(20, Math.min(500, maxOrdersWindow));
        List<Order> orders = orderRepository != null ? orderRepository.findAll() : List.of();
        if (orders != null && orders.size() > limit) {
            orders = orders.subList(orders.size() - limit, orders.size());
        }

        Map<String, ActorNode> actorMap = new LinkedHashMap<>();
        if (orders != null) {
            for (Order o : orders) {
                if (o == null) continue;
                User u = o.getUser();
                String key;
                String type;
                String label;
                if (u != null && u.getId() != null) {
                    key = "USER-" + u.getId();
                    type = "REGISTERED_ACCOUNT";
                    label = (u.getEmail() != null ? u.getEmail() : "User #" + u.getId());
                } else {
                    String ph = normalizeDigits(o.getRecipientPhone());
                    key = "GUEST-" + (!ph.isEmpty() ? ph : "ORD-" + o.getId());
                    type = "GUEST_CHECKOUT";
                    label = (o.getRecipientName() != null ? o.getRecipientName() : "Guest") + " (" + o.getOrderCode() + ")";
                }

                ActorNode node = actorMap.computeIfAbsent(key, k -> new ActorNode(key, type, label));
                node.totalOrders++;
                if (o.getStatus() == OrderStatus.CANCELLED) {
                    node.cancelledOrders++;
                }
                if ("UTE2026".equalsIgnoreCase(o.getAppliedCouponCode())
                        || (o.getDiscountAmount() != null && o.getDiscountAmount().signum() > 0 && node.totalOrders == 1)) {
                    node.welcomeVoucherUses++;
                }
                String normPhone = normalizeDigits(o.getRecipientPhone());
                if (normPhone.length() >= 8 && !"0900000000".equals(normPhone)) {
                    node.phones.add(normPhone);
                }
                if (o.getDeliveryAddress() != null && !o.getDeliveryAddress().isBlank()
                        && !o.getDeliveryAddress().contains("Nhận tại cửa hàng")) {
                    node.addresses.add(o.getDeliveryAddress());
                }
            }
        }

        if (auditLogRepository != null) {
            List<AuditLog> logs = auditLogRepository.findAll();
            if (logs != null) {
                for (AuditLog al : logs) {
                    if (al == null || al.getUser() == null || al.getUser().getId() == null) continue;
                    String key = "USER-" + al.getUser().getId();
                    ActorNode node = actorMap.get(key);
                    if (node != null && al.getIpAddress() != null && !al.getIpAddress().isBlank()
                            && !"127.0.0.1".equals(al.getIpAddress()) && !"0:0:0:0:0:0:0:1".equals(al.getIpAddress())) {
                        node.ips.add(al.getIpAddress().trim());
                    }
                }
            }
        }

        List<ActorNode> nodes = new ArrayList<>(actorMap.values());
        int n = nodes.size();
        double[][] adj = new double[n][n];
        String[][] edgeReason = new String[n][n];
        int[] dsuParent = new int[n];
        for (int i = 0; i < n; i++) dsuParent[i] = i;

        int totalEdges = 0;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                ActorNode a = nodes.get(i);
                ActorNode b = nodes.get(j);
                double weight = 0.0;
                List<String> reasons = new ArrayList<>();

                // 1) Exact normalized phone collision across distinct accounts
                if (!Collections.disjoint(a.phones, b.phones)) {
                    weight += 1.0;
                    reasons.add("SHARED_RECIPIENT_PHONE");
                }
                // 2) Shared non-loopback IP address
                if (!Collections.disjoint(a.ips, b.ips)) {
                    weight += 0.80;
                    reasons.add("SHARED_CLIENT_IP");
                }
                // 3) High-Jaccard delivery address overlap
                double maxJaccard = 0.0;
                for (String addrA : a.addresses) {
                    for (String addrB : b.addresses) {
                        maxJaccard = Math.max(maxJaccard, computeAddressJaccardSimilarity(addrA, addrB));
                    }
                }
                if (maxJaccard >= 0.72) {
                    weight += maxJaccard;
                    reasons.add("FUZZY_ADDRESS_MATCH");
                }

                if (weight > 0.0) {
                    adj[i][j] = weight;
                    adj[j][i] = weight;
                    String joinedReason = String.join("+", reasons);
                    edgeReason[i][j] = joinedReason;
                    edgeReason[j][i] = joinedReason;
                    dsuUnion(dsuParent, i, j);
                    totalEdges++;
                }
            }
        }

        double[] seedRisk = new double[n];
        int[] degree = new int[n];
        for (int i = 0; i < n; i++) {
            ActorNode a = nodes.get(i);
            int deg = 0;
            for (int j = 0; j < n; j++) {
                if (adj[i][j] > 0) deg++;
            }
            degree[i] = deg;
            double cancelRatio = a.totalOrders > 0 ? (double) a.cancelledOrders / a.totalOrders : 0.0;
            double voucherSignal = a.welcomeVoucherUses > 0 && deg > 0 ? 0.45 : 0.0;
            seedRisk[i] = Math.min(1.0, 0.05 + 0.55 * cancelRatio + voucherSignal + 0.12 * Math.min(deg, 4));
        }

        PageRankResult pr = computePersonalizedPageRank(adj, seedRisk, DAMPING_FACTOR);

        // Extract multi-member connected collusion clusters via DSU roots
        Map<Integer, List<Integer>> components = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            components.computeIfAbsent(dsuFind(dsuParent, i), k -> new ArrayList<>()).add(i);
        }

        List<FraudRingGraphReportDto.CollusionRingCluster> rings = new ArrayList<>();
        int clusterSeq = 1;
        for (List<Integer> comp : components.values()) {
            if (comp.size() < 2) continue;
            int edgeCount = 0;
            double maxPr = 0.0;
            Map<String, Integer> reasonFreq = new HashMap<>();
            List<String> memberLabels = new ArrayList<>();

            for (int idx = 0; idx < comp.size(); idx++) {
                int u = comp.get(idx);
                maxPr = Math.max(maxPr, pr.scores()[u]);
                memberLabels.add(nodes.get(u).nodeId + " (" + nodes.get(u).label + ")");
                for (int idx2 = idx + 1; idx2 < comp.size(); idx2++) {
                    int v = comp.get(idx2);
                    if (adj[u][v] > 0) {
                        edgeCount++;
                        reasonFreq.merge(edgeReason[u][v], 1, Integer::sum);
                    }
                }
            }

            int vCount = comp.size();
            double density = vCount > 1 ? (2.0 * edgeCount) / (vCount * (vCount - 1.0)) : 0.0;
            String primaryVector = reasonFreq.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("SHARED_ATTRIBUTE");
            double normalizedRisk = Math.min(100.0, maxPr * n * 28.0 + vCount * 12.0);
            String threat = normalizedRisk >= 65.0 || vCount >= 3 ? "CRITICAL_RING" : "SUSPICIOUS_PAIR";
            String mitigation = threat.equals("CRITICAL_RING")
                    ? "Khóa ưu đãi UTE2026 trên cụm thiết bị/SĐT này và bắt buộc thanh toán trả trước (VietQR/VNPAY)"
                    : "Yêu cầu xác thực OTP SĐT người nhận trước khi giao đơn COD";

            rings.add(FraudRingGraphReportDto.CollusionRingCluster.builder()
                    .clusterId(clusterSeq++)
                    .memberCount(vCount)
                    .sharedEdgeCount(edgeCount)
                    .edgeDensity(round3(density))
                    .maxPageRankRiskScore(round4(maxPr))
                    .primaryLinkageVector(primaryVector)
                    .ringThreatLevel(threat)
                    .memberIdentifiers(memberLabels)
                    .recommendedMitigation(mitigation)
                    .build());
        }

        rings.sort(Comparator.comparingInt(FraudRingGraphReportDto.CollusionRingCluster::getMemberCount).reversed()
                .thenComparing(Comparator.comparingDouble(FraudRingGraphReportDto.CollusionRingCluster::getMaxPageRankRiskScore).reversed()));

        List<FraudRingGraphReportDto.RankedRiskNode> rankedNodes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ActorNode a = nodes.get(i);
            double prScore = pr.scores()[i];
            String verdict = (degree[i] >= 2 || prScore * Math.max(1, n) >= 1.8)
                    ? "COLLUSION_SUSPECT"
                    : (a.cancelledOrders >= 2 ? "ELEVATED_CANCEL_RISK" : "CLEAN");
            rankedNodes.add(FraudRingGraphReportDto.RankedRiskNode.builder()
                    .nodeId(a.nodeId)
                    .nodeType(a.nodeType)
                    .displayLabel(a.label)
                    .degreeCentrality(degree[i])
                    .seedIntrinsicRisk(round3(seedRisk[i]))
                    .personalizedPageRankScore(round4(prScore))
                    .riskVerdict(verdict)
                    .build());
        }
        rankedNodes.sort(Comparator.comparingDouble(FraudRingGraphReportDto.RankedRiskNode::getPersonalizedPageRankScore).reversed());
        if (rankedNodes.size() > 10) {
            rankedNodes = new ArrayList<>(rankedNodes.subList(0, 10));
        }

        return FraudRingGraphReportDto.builder()
                .algorithm("Shared-Attribute Bipartite Entity Graph + Disjoint-Set Collusion Clusters + Personalized PageRank")
                .totalEntitiesAnalyzed(n)
                .totalSharedAttributeEdges(totalEdges)
                .suspiciousCollusionRingsCount(rings.size())
                .powerIterationSteps(pr.iterations())
                .pageRankConverged(pr.converged())
                .detectedRings(rings)
                .topRiskNodes(rankedNodes)
                .build();
    }

    private static int dsuFind(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    private static void dsuUnion(int[] parent, int a, int b) {
        int ra = dsuFind(parent, a);
        int rb = dsuFind(parent, b);
        if (ra != rb) parent[rb] = ra;
    }

    private static String normalizeDigits(String phone) {
        if (phone == null) return "";
        String d = phone.replaceAll("\\D+", "");
        if (d.startsWith("84") && d.length() >= 10) {
            d = "0" + d.substring(2);
        }
        return d;
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }
}
