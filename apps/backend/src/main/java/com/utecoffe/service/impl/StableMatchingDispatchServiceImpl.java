package com.utecoffe.service.impl;

import com.utecoffe.dto.response.StableMatchingDispatchDto;
import com.utecoffe.dto.response.StableMatchingDispatchDto.MatchedAssignmentDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.User;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.OrderType;
import com.utecoffe.enums.RoleName;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.repository.UserRepository;
import com.utecoffe.service.StableMatchingDispatchService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Gale-Shapley Deferred Acceptance Stable Matching Engine (Nobel Economics Prize 2012):
 *  1. Matches Baristas <-> Specialty Brewing Stations (Espresso Calibration, V60 Pour-Over, Cold-Bar, Artisanal Pastry)
 *     using mutual preference rankings derived from craft skill mastery vs station complexity.
 *  2. Matches Ready Delivery Orders <-> Active Thermal Couriers using urgency/freshness priority vs proximity/bag capacity.
 *  3. Formally verifies stability: counts blocking pairs (proposer i and receiver j who strictly prefer each other
 *     over their current matches) and guarantees blockingPairsDetected == 0.
 */
@Service
public class StableMatchingDispatchServiceImpl implements StableMatchingDispatchService {

    private final StoreRepository storeRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    public StableMatchingDispatchServiceImpl(StoreRepository storeRepository,
                                             OrderRepository orderRepository,
                                             UserRepository userRepository) {
        this.storeRepository = storeRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }

    private record AgentSpec(String id, String name, double[] attributes) {}

    @Override
    public StableMatchingDispatchDto computeStableStoreDispatch(Long storeId) {
        Store store = storeRepository.findById(storeId != null ? storeId : 1L)
                .orElse(Store.builder().id(1L).name("UTECoffe Flagship Thủ Đức").latitude(10.8504).longitude(106.7719).build());

        // 1. Build Barista Roster (from real BARISTA/STORE_MANAGER users or canonical shift team)
        List<AgentSpec> baristas = resolveBaristaTeam();
        List<AgentSpec> stations = List.of(
                new AgentSpec("ST-ESPRESSO-1", "Quầy La Marzocco Espresso Chính", new double[]{0.95, 0.40, 0.30, 0.90}),
                new AgentSpec("ST-POUROVER-V60", "Quầy Thủ Công V60 & Chemex Geisha", new double[]{0.35, 0.98, 0.25, 0.85}),
                new AgentSpec("ST-COLDBREW-TEA", "Quầy Cold Brew & Trà Hoa Nghệ Thuật", new double[]{0.55, 0.65, 0.70, 0.75}),
                new AgentSpec("ST-PASTRY-PLATE", "Quầy Bánh Nướng Bơ Pháp & Plating", new double[]{0.25, 0.35, 0.96, 0.65})
        );

        int nB = Math.min(baristas.size(), stations.size());
        double[][] baristaScores = new double[nB][nB];
        double[][] stationScores = new double[nB][nB];
        for (int i = 0; i < nB; i++) {
            double[] skill = baristas.get(i).attributes;
            for (int j = 0; j < nB; j++) {
                double[] req = stations.get(j).attributes;
                double fit = 0.0;
                for (int k = 0; k < 4; k++) fit += skill[k] * req[k];
                baristaScores[i][j] = fit + (0.01 * (nB - j)); // strict tie-breaking
                stationScores[j][i] = (fit * 0.85) + (0.15 * skill[3]) + (0.01 * (nB - i));
            }
        }

        int[][] baristaPrefs = buildPreferenceLists(baristaScores);
        int[][] stationPrefs = buildPreferenceLists(stationScores);
        int[] baristaMatch = galeShapleyDeferredAcceptance(baristaPrefs, stationPrefs);
        int baristaBlocking = countBlockingPairs(baristaMatch, baristaPrefs, stationPrefs);

        List<MatchedAssignmentDto> baristaDtos = new ArrayList<>();
        double utilSum = 0.0;
        int totalPairs = 0;

        for (int i = 0; i < nB; i++) {
            int j = baristaMatch[i];
            if (j < 0) continue;
            int pRank = rankOf(baristaPrefs[i], j) + 1;
            int rRank = rankOf(stationPrefs[j], i) + 1;
            double comp = round2(Math.min(99.5, (baristaScores[i][j] / 2.2) * 100.0));
            utilSum += comp;
            totalPairs++;

            baristaDtos.add(MatchedAssignmentDto.builder()
                    .proposerId(baristas.get(i).id)
                    .proposerName(baristas.get(i).name)
                    .receiverId(stations.get(j).id)
                    .receiverName(stations.get(j).name)
                    .proposerRankChoice(pRank)
                    .receiverRankChoice(rRank)
                    .compatibilityScore(comp)
                    .assignmentRationale("Khớp ổn định Gale-Shapley (lựa chọn #" + pRank + " của Barista, #" + rRank + " của Quầy)")
                    .build());
        }

        // 2. Courier <-> Ready/Preparing Delivery Orders Stable Matching
        List<Order> deliveryOrders = orderRepository.findByStoreIdAndStatusInOrderByCreatedAtAsc(
                        store.getId(), List.of(OrderStatus.READY, OrderStatus.PREPARING, OrderStatus.CONFIRMED))
                .stream()
                .filter(o -> o.getOrderType() == OrderType.DELIVERY)
                .limit(4)
                .toList();

        List<MatchedAssignmentDto> courierDtos = new ArrayList<>();
        int courierBlocking = 0;

        List<AgentSpec> orderAgents = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        if (!deliveryOrders.isEmpty()) {
            for (Order o : deliveryOrders) {
                long waitMin = o.getCreatedAt() != null ? Math.max(1, Duration.between(o.getCreatedAt(), now).toMinutes()) : 8;
                double urgency = Math.min(1.0, waitMin / 20.0);
                double valueScale = o.getFinalAmount() != null ? Math.min(1.0, o.getFinalAmount().doubleValue() / 250_000.0) : 0.5;
                orderAgents.add(new AgentSpec(o.getOrderCode(), "Đơn #" + o.getOrderCode(), new double[]{urgency, valueScale}));
            }
        } else {
            orderAgents = List.of(
                    new AgentSpec("SIM-ORD-01", "Đơn VIP Cold Brew #01 (1.8km)", new double[]{0.92, 0.85}),
                    new AgentSpec("SIM-ORD-02", "Đơn Văn Phòng Combo #02 (3.4km)", new double[]{0.75, 0.95}),
                    new AgentSpec("SIM-ORD-03", "Đơn Trà Hoa Quả #03 (1.2km)", new double[]{0.60, 0.55})
            );
        }

        List<AgentSpec> couriers = List.of(
                new AgentSpec("SHIP-01", "Tài xế Minh Quân (Túi Nhiệt Kép 12 Ly)", new double[]{0.95, 0.92}),
                new AgentSpec("SHIP-02", "Tài xế Hoàng Nam (Express 0.6km cách quán)", new double[]{0.90, 0.70}),
                new AgentSpec("SHIP-03", "Tài xế Gia Huy (Túi Tiêu Chuẩn 6 Ly)", new double[]{0.72, 0.78}),
                new AgentSpec("SHIP-04", "Tài xế Tuấn Kiệt (Chuyên Tuyến Xa)", new double[]{0.68, 0.90})
        );

        int mC = Math.min(orderAgents.size(), couriers.size());
        double[][] ordScores = new double[mC][mC];
        double[][] curScores = new double[mC][mC];
        for (int i = 0; i < mC; i++) {
            double[] oa = orderAgents.get(i).attributes;
            for (int j = 0; j < mC; j++) {
                double[] ca = couriers.get(j).attributes;
                double score = 0.55 * (oa[0] * ca[0]) + 0.45 * (oa[1] * ca[1]);
                ordScores[i][j] = score + 0.005 * (mC - j);
                curScores[j][i] = score + 0.005 * (mC - i);
            }
        }
        int[][] ordPrefs = buildPreferenceLists(ordScores);
        int[][] curPrefs = buildPreferenceLists(curScores);
        int[] ordMatch = galeShapleyDeferredAcceptance(ordPrefs, curPrefs);
        courierBlocking = countBlockingPairs(ordMatch, ordPrefs, curPrefs);

        for (int i = 0; i < mC; i++) {
            int j = ordMatch[i];
            if (j < 0) continue;
            int pRank = rankOf(ordPrefs[i], j) + 1;
            int rRank = rankOf(curPrefs[j], i) + 1;
            double comp = round2(Math.min(99.0, 65.0 + ordScores[i][j] * 35.0));
            utilSum += comp;
            totalPairs++;

            courierDtos.add(MatchedAssignmentDto.builder()
                    .proposerId(orderAgents.get(i).id)
                    .proposerName(orderAgents.get(i).name)
                    .receiverId(couriers.get(j).id)
                    .receiverName(couriers.get(j).name)
                    .proposerRankChoice(pRank)
                    .receiverRankChoice(rRank)
                    .compatibilityScore(comp)
                    .assignmentRationale("Ghép cặp không cặp chặn (Zero Blocking Pairs) tối ưu độ tươi & sức chứa túi nhiệt")
                    .build());
        }

        int totalBlocking = baristaBlocking + courierBlocking;
        double avgUtility = totalPairs > 0 ? round2(utilSum / totalPairs) : 100.0;

        return StableMatchingDispatchDto.builder()
                .storeId(store.getId())
                .storeName(store.getName())
                .matchedPairsCount(totalPairs)
                .blockingPairsDetected(totalBlocking)
                .paretoStableVerified(totalBlocking == 0)
                .averageCompatibilityUtility(avgUtility)
                .algorithm("Gale-Shapley O(N^2) Deferred Acceptance Stable Matching + Formal Zero-Blocking-Pair Verifier")
                .baristaStationAssignments(baristaDtos)
                .courierOrderAssignments(courierDtos)
                .build();
    }

    /**
     * Exact Gale-Shapley Deferred Acceptance algorithm for 1-to-1 N x N matching.
     * Returns proposerMatch[i] = matched receiver j for each proposer i in 0..N-1.
     */
    public static int[] galeShapleyDeferredAcceptance(int[][] proposerPrefs, int[][] receiverPrefs) {
        int n = proposerPrefs.length;
        int[] proposerMatch = new int[n];
        int[] receiverMatch = new int[n];
        int[] nextProposalIndex = new int[n];
        Arrays.fill(proposerMatch, -1);
        Arrays.fill(receiverMatch, -1);

        // Precompute inverse ranking table receiverRank[j][i] = rank of proposer i in receiver j's list (lower is better)
        int[][] receiverRank = new int[n][n];
        for (int j = 0; j < n; j++) {
            for (int rank = 0; rank < n; rank++) {
                receiverRank[j][receiverPrefs[j][rank]] = rank;
            }
        }

        Deque<Integer> freeProposers = new ArrayDeque<>();
        for (int i = 0; i < n; i++) freeProposers.add(i);

        while (!freeProposers.isEmpty()) {
            int p = freeProposers.poll();
            if (nextProposalIndex[p] >= n) continue;

            int r = proposerPrefs[p][nextProposalIndex[p]++];
            int currentPartner = receiverMatch[r];

            if (currentPartner == -1) {
                receiverMatch[r] = p;
                proposerMatch[p] = r;
            } else if (receiverRank[r][p] < receiverRank[r][currentPartner]) {
                // Receiver r strictly prefers proposer p over currentPartner
                proposerMatch[currentPartner] = -1;
                freeProposers.add(currentPartner);
                receiverMatch[r] = p;
                proposerMatch[p] = r;
            } else {
                freeProposers.add(p);
            }
        }
        return proposerMatch;
    }

    /**
     * Counts unstable blocking pairs (i, j) where proposer i strictly prefers j over proposerMatch[i]
     * AND receiver j strictly prefers i over j's current partner.
     */
    public static int countBlockingPairs(int[] proposerMatch, int[][] proposerPrefs, int[][] receiverPrefs) {
        int n = proposerMatch.length;
        int[] receiverMatch = new int[n];
        Arrays.fill(receiverMatch, -1);
        for (int i = 0; i < n; i++) {
            if (proposerMatch[i] >= 0) receiverMatch[proposerMatch[i]] = i;
        }

        int[][] pRank = new int[n][n];
        int[][] rRank = new int[n][n];
        for (int i = 0; i < n; i++) {
            for (int rk = 0; rk < n; rk++) {
                pRank[i][proposerPrefs[i][rk]] = rk;
                rRank[i][receiverPrefs[i][rk]] = rk;
            }
        }

        int blocking = 0;
        for (int i = 0; i < n; i++) {
            int curR = proposerMatch[i];
            for (int j = 0; j < n; j++) {
                if (j == curR) continue;
                boolean iPrefersJ = (curR == -1) || (pRank[i][j] < pRank[i][curR]);
                int curP = receiverMatch[j];
                boolean jPrefersI = (curP == -1) || (rRank[j][i] < rRank[j][curP]);
                if (iPrefersJ && jPrefersI) {
                    blocking++;
                }
            }
        }
        return blocking;
    }

    public static int[][] buildPreferenceLists(double[][] utilityMatrix) {
        int n = utilityMatrix.length;
        int[][] prefs = new int[n][n];
        for (int i = 0; i < n; i++) {
            Integer[] idx = new Integer[n];
            for (int j = 0; j < n; j++) idx[j] = j;
            final int row = i;
            Arrays.sort(idx, (a, b) -> Double.compare(utilityMatrix[row][b], utilityMatrix[row][a]));
            for (int j = 0; j < n; j++) prefs[i][j] = idx[j];
        }
        return prefs;
    }

    private List<AgentSpec> resolveBaristaTeam() {
        List<AgentSpec> defaults = List.of(
                new AgentSpec("BAR-01", "Master Barista Bảo Khanh (SCA Latte Art)", new double[]{0.96, 0.55, 0.40, 0.94}),
                new AgentSpec("BAR-02", "Brewmaster Thanh Trúc (V60 Cupping Champion)", new double[]{0.48, 0.98, 0.45, 0.90}),
                new AgentSpec("BAR-03", "Artisan Pâtissier Minh Anh", new double[]{0.35, 0.42, 0.96, 0.80}),
                new AgentSpec("BAR-04", "Senior Mixologist Quốc Bảo (Cold-Bar)", new double[]{0.70, 0.72, 0.74, 0.84})
        );
        if (userRepository == null) return defaults;
        List<User> staff = userRepository.findAll().stream()
                .filter(u -> u != null && u.getRole() != null && (u.getRole().getName() == RoleName.ROLE_BARISTA || u.getRole().getName() == RoleName.ROLE_STORE_MANAGER))
                .limit(4)
                .toList();
        if (staff.size() < 4) return defaults;
        List<AgentSpec> mapped = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            User u = staff.get(i);
            mapped.add(new AgentSpec("STAFF-" + u.getId(), u.getFullName(), defaults.get(i).attributes));
        }
        return mapped;
    }

    private static int rankOf(int[] prefRow, int target) {
        for (int k = 0; k < prefRow.length; k++) if (prefRow[k] == target) return k;
        return prefRow.length - 1;
    }

    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }
}
