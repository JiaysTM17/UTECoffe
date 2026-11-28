package com.utecoffe.service.impl;

import com.utecoffe.dto.response.SpatialHuffCatchmentDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreTable;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.repository.StoreTableRepository;
import com.utecoffe.service.SpatialHuffGravityService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Spatial Retail Catchment & Branch Cannibalization Analyzer via Huff Probabilistic Gravity Model
 * and Weiszfeld Iterative Geodesic Geometric Median.
 *
 * 1. Huff Retail Gravity Model:
 *    U_{ij} = A_j^alpha * max(d_min, D_{ij})^(-lambda)
 *    P_{ij} = U_{ij} / ( U_{i,competitor} + sum_{k=1}^{M} U_{ik} )
 *    where A_j is store j's attractiveness (seating capacity + historical demand + flagship rating)
 *    and D_{ij} is Haversine distance (km) from demand zone i to store j.
 * 2. Weiszfeld Algorithm:
 *    Iteratively solves min_x sum_i w_i * ||x - z_i||_2 for the demand-weighted spatial median:
 *    x^{(t+1)} = ( sum_i (w_i * z_i / ||x^{(t)} - z_i||) ) / ( sum_i (w_i / ||x^{(t)} - z_i||) ).
 * 3. Net Incremental vs. Self-Cannibalization Expansion Site Evaluation across candidate urban hubs.
 */
@Service
public class SpatialHuffGravityServiceImpl implements SpatialHuffGravityService {

    private static final double EARTH_RADIUS_KM = 6371.0088;
    private static final double MIN_DISTANCE_FLOOR_KM = 0.35;
    private static final double OUTSIDE_COMPETITOR_UTILITY = 1.65; // Local specialty & chain competitors in each zone

    private record DemandZone(String name, double lat, double lon, double potentialDailyCups) {}

    private static final List<DemandZone> HCMC_URBAN_ZONES = List.of(
            new DemandZone("Làng Đại Học & Võ Văn Ngân (Thủ Đức)", 10.8508, 106.7722, 620),
            new DemandZone("Phố Đi Bộ Nguyễn Huệ & Đồng Khởi (Quận 1)", 10.7745, 106.7035, 780),
            new DemandZone("Thảo Điền & Xuân Thủy (Quận 2)", 10.8042, 106.7335, 540),
            new DemandZone("Phú Mỹ Hưng & Hồ Bán Nguyệt (Quận 7)", 10.7295, 106.7218, 610),
            new DemandZone("Hồ Con Rùa & Phạm Ngọc Thạch (Quận 3)", 10.7827, 106.6959, 580),
            new DemandZone("Landmark 81 & Điện Biên Phủ (Bình Thạnh)", 10.7951, 106.7218, 650),
            new DemandZone("Phan Xích Long Culinary Hub (Phú Nhuận)", 10.7992, 106.6803, 520),
            new DemandZone("Sân Bay & Trường Sơn Office Hub (Tân Bình)", 10.8105, 106.6650, 490),
            new DemandZone("Khu Công Nghệ Cao SHTP (TP. Thủ Đức)", 10.8412, 106.8098, 470),
            new DemandZone("Đại Học Bách Khoa & Lý Thường Kiệt (Quận 10)", 10.7726, 106.6579, 530)
    );

    private final StoreRepository storeRepository;
    private final StoreTableRepository storeTableRepository;
    private final OrderRepository orderRepository;

    public SpatialHuffGravityServiceImpl(StoreRepository storeRepository,
                                         StoreTableRepository storeTableRepository,
                                         OrderRepository orderRepository) {
        this.storeRepository = storeRepository;
        this.storeTableRepository = storeTableRepository;
        this.orderRepository = orderRepository;
    }

    /**
     * Computes Huff capture probability vector P_{i,0..M-1} (plus outside option at index M) so sum = 1.0.
     */
    public static double[] computeHuffCaptureProbabilities(double zoneLat, double zoneLon,
                                                           double[] storeLats, double[] storeLons,
                                                           double[] storeAttractiveness,
                                                           double alpha, double lambda,
                                                           double outsideCompetitorUtility) {
        int m = storeLats.length;
        double[] probs = new double[m + 1];
        double totalUtility = Math.max(0.0, outsideCompetitorUtility);
        double[] storeUtil = new double[m];

        for (int j = 0; j < m; j++) {
            double distKm = Math.max(MIN_DISTANCE_FLOOR_KM, haversineKm(zoneLat, zoneLon, storeLats[j], storeLons[j]));
            double attrTerm = Math.pow(Math.max(1.0, storeAttractiveness[j]), alpha);
            double distTerm = Math.pow(distKm, -lambda);
            storeUtil[j] = attrTerm * distTerm;
            totalUtility += storeUtil[j];
        }

        if (totalUtility <= 1e-12) {
            probs[m] = 1.0;
            return probs;
        }
        for (int j = 0; j < m; j++) {
            probs[j] = storeUtil[j] / totalUtility;
        }
        probs[m] = Math.max(0.0, outsideCompetitorUtility) / totalUtility;
        return probs;
    }

    /**
     * Weiszfeld iterative solver for the weighted geometric median (minimizing sum_i w_i * ||x - z_i||_2).
     */
    public static double[] computeWeiszfeldMedian(double[] lats, double[] lons, double[] weights) {
        int n = lats.length;
        if (n == 0) return new double[]{10.7769, 106.7009};

        double wSum = 0.0;
        double curLat = 0.0;
        double curLon = 0.0;
        for (int i = 0; i < n; i++) {
            double w = Math.max(1e-6, weights[i]);
            curLat += w * lats[i];
            curLon += w * lons[i];
            wSum += w;
        }
        curLat /= wSum;
        curLon /= wSum;

        for (int iter = 0; iter < 100; iter++) {
            double numLat = 0.0;
            double numLon = 0.0;
            double denom = 0.0;
            for (int i = 0; i < n; i++) {
                double dist = Math.max(1e-5, haversineKm(curLat, curLon, lats[i], lons[i]));
                double inv = Math.max(1e-6, weights[i]) / dist;
                numLat += inv * lats[i];
                numLon += inv * lons[i];
                denom += inv;
            }
            double nextLat = numLat / denom;
            double nextLon = numLon / denom;
            if (haversineKm(curLat, curLon, nextLat, nextLon) < 1e-6) {
                curLat = nextLat;
                curLon = nextLon;
                break;
            }
            curLat = nextLat;
            curLon = nextLon;
        }
        return new double[]{round6(curLat), round6(curLon)};
    }

    @Override
    public SpatialHuffCatchmentDto evaluateCatchmentAndOptimalExpansion(double alpha, double lambda) {
        double safeAlpha = Math.max(0.4, Math.min(2.5, alpha));
        double safeLambda = Math.max(0.8, Math.min(3.5, lambda));

        List<Store> stores = storeRepository != null ? storeRepository.findByIsActiveTrue() : List.of();
        if (stores == null || stores.isEmpty()) {
            stores = List.of(
                    Store.builder().id(1L).name("UTECoffe Flagship Thủ Đức").latitude(10.8504).longitude(106.7719).isActive(true).build(),
                    Store.builder().id(2L).name("UTECoffe Đồng Khởi Quận 1").latitude(10.7769).longitude(106.7009).isActive(true).build()
            );
        }

        Map<Long, Integer> orderCountsByStore = new HashMap<>();
        if (orderRepository != null) {
            List<Order> allOrders = orderRepository.findAll();
            if (allOrders != null) {
                for (Order o : allOrders) {
                    if (o != null && o.getStatus() != OrderStatus.CANCELLED && o.getStore() != null && o.getStore().getId() != null) {
                        orderCountsByStore.merge(o.getStore().getId(), 1, Integer::sum);
                    }
                }
            }
        }

        int M = stores.size();
        double[] storeLats = new double[M];
        double[] storeLons = new double[M];
        double[] storeAttr = new double[M];

        for (int j = 0; j < M; j++) {
            Store s = stores.get(j);
            storeLats[j] = s.getLatitude() != null ? s.getLatitude() : (10.7769 + j * 0.035);
            storeLons[j] = s.getLongitude() != null ? s.getLongitude() : (106.7009 + j * 0.030);

            int seats = 32;
            if (storeTableRepository != null && s.getId() != null) {
                List<StoreTable> tables = storeTableRepository.findByStoreIdAndIsActiveTrue(s.getId());
                if (tables != null && !tables.isEmpty()) {
                    seats = tables.stream().mapToInt(t -> t.getCapacity() != null ? t.getCapacity() : 2).sum();
                }
            }
            int orders = orderCountsByStore.getOrDefault(s.getId(), 20);
            storeAttr[j] = round2(2.0 + (seats / 18.0) + Math.log1p(orders) * 0.85);
        }

        // Baseline network capture across urban demand zones
        double[] capturedByStore = new double[M];
        double[] unmetZoneWeights = new double[HCMC_URBAN_ZONES.size()];
        double[] zLats = new double[HCMC_URBAN_ZONES.size()];
        double[] zLons = new double[HCMC_URBAN_ZONES.size()];
        double totalCurrentCaptured = 0.0;

        for (int i = 0; i < HCMC_URBAN_ZONES.size(); i++) {
            DemandZone z = HCMC_URBAN_ZONES.get(i);
            zLats[i] = z.lat();
            zLons[i] = z.lon();
            double[] probs = computeHuffCaptureProbabilities(
                    z.lat(), z.lon(), storeLats, storeLons, storeAttr,
                    safeAlpha, safeLambda, OUTSIDE_COMPETITOR_UTILITY);
            double chainShare = 0.0;
            for (int j = 0; j < M; j++) {
                double cups = z.potentialDailyCups() * probs[j];
                capturedByStore[j] += cups;
                totalCurrentCaptured += cups;
                chainShare += probs[j];
            }
            unmetZoneWeights[i] = z.potentialDailyCups() * Math.max(0.05, 1.0 - chainShare);
        }

        double[] weiszfeldCenter = computeWeiszfeldMedian(zLats, zLons, unmetZoneWeights);

        List<SpatialHuffCatchmentDto.StoreCatchmentMetrics> storeMetrics = new ArrayList<>();
        for (int j = 0; j < M; j++) {
            Store s = stores.get(j);
            double minDist = Double.POSITIVE_INFINITY;
            String nearestName = "N/A (Chi nhánh độc lập)";
            for (int k = 0; k < M; k++) {
                if (k == j) continue;
                double d = haversineKm(storeLats[j], storeLons[j], storeLats[k], storeLons[k]);
                if (d < minDist) {
                    minDist = d;
                    nearestName = stores.get(k).getName();
                }
            }
            double siblingDist = Double.isInfinite(minDist) ? 0.0 : round2(minDist);
            double cannibalExposure = Double.isInfinite(minDist) ? 0.0 : round2(Math.min(45.0, 38.0 * Math.exp(-0.42 * minDist)));
            double sharePct = totalCurrentCaptured > 0 ? round2(capturedByStore[j] / totalCurrentCaptured * 100.0) : 0.0;

            storeMetrics.add(SpatialHuffCatchmentDto.StoreCatchmentMetrics.builder()
                    .storeId(s.getId())
                    .storeName(s.getName())
                    .latitude(round6(storeLats[j]))
                    .longitude(round6(storeLons[j]))
                    .compositeAttractivenessScore(storeAttr[j])
                    .marketSharePercent(sharePct)
                    .expectedDailyCapturedCups(round2(capturedByStore[j]))
                    .cannibalizationExposurePercent(cannibalExposure)
                    .nearestSiblingStoreName(nearestName)
                    .nearestSiblingDistanceKm(siblingDist)
                    .build());
        }

        // Evaluate candidate expansion sites (including Weiszfeld unmet-demand median + underserved districts)
        List<DemandZone> expansionPool = new ArrayList<>(HCMC_URBAN_ZONES);
        expansionPool.add(new DemandZone("Tâm Trung Vị Không Gian Weiszfeld (Unmet Demand Hub)", weiszfeldCenter[0], weiszfeldCenter[1], 600));

        double newStoreAttr = Arrays.stream(storeAttr).average().orElse(5.5);
        List<SpatialHuffCatchmentDto.ExpansionSiteCandidate> evaluatedCandidates = new ArrayList<>();

        for (DemandZone cand : expansionPool) {
            // Skip locations practically on top of an existing UTECoffe store (< 0.9 km)
            boolean tooClose = false;
            for (int j = 0; j < M; j++) {
                if (haversineKm(cand.lat(), cand.lon(), storeLats[j], storeLons[j]) < 0.9) {
                    tooClose = true;
                    break;
                }
            }
            if (tooClose) continue;

            double[] extLats = Arrays.copyOf(storeLats, M + 1);
            double[] extLons = Arrays.copyOf(storeLons, M + 1);
            double[] extAttr = Arrays.copyOf(storeAttr, M + 1);
            extLats[M] = cand.lat();
            extLons[M] = cand.lon();
            extAttr[M] = newStoreAttr;

            double newStoreGrossCups = 0.0;
            double existingStoresPostExpansionCups = 0.0;

            for (DemandZone z : HCMC_URBAN_ZONES) {
                double[] probs = computeHuffCaptureProbabilities(
                        z.lat(), z.lon(), extLats, extLons, extAttr,
                        safeAlpha, safeLambda, OUTSIDE_COMPETITOR_UTILITY);
                for (int j = 0; j < M; j++) {
                    existingStoresPostExpansionCups += z.potentialDailyCups() * probs[j];
                }
                newStoreGrossCups += z.potentialDailyCups() * probs[M];
            }

            double cannibalized = Math.max(0.0, totalCurrentCaptured - existingStoresPostExpansionCups);
            double netIncremental = Math.max(0.0, newStoreGrossCups - cannibalized);
            double cannibalRate = newStoreGrossCups > 0 ? (cannibalized / newStoreGrossCups * 100.0) : 0.0;

            String verdict = cannibalRate <= 18.0
                    ? "BLUE_OCEAN_FLAGSHIP (Tăng trưởng ròng cao, xâm thực nội bộ thấp)"
                    : (cannibalRate <= 30.0 ? "STRATEGIC_INFILL (Mở rộng mật độ có kiểm soát)" : "HIGH_CANNIBALIZATION_WARNING (Trùng vùng phủ sóng)");

            evaluatedCandidates.add(SpatialHuffCatchmentDto.ExpansionSiteCandidate.builder()
                    .zoneLabel(cand.name())
                    .latitude(round6(cand.lat()))
                    .longitude(round6(cand.lon()))
                    .grossCapturedDailyCups(round2(newStoreGrossCups))
                    .cannibalizedExistingCups(round2(cannibalized))
                    .netIncrementalDailyCups(round2(netIncremental))
                    .cannibalizationRatePercent(round2(cannibalRate))
                    .strategicVerdict(verdict)
                    .build());
        }

        evaluatedCandidates.sort(Comparator.comparingDouble(SpatialHuffCatchmentDto.ExpansionSiteCandidate::getNetIncrementalDailyCups).reversed());
        if (evaluatedCandidates.size() > 5) {
            evaluatedCandidates = new ArrayList<>(evaluatedCandidates.subList(0, 5));
        }

        SpatialHuffCatchmentDto.ExpansionSiteCandidate bestSite = evaluatedCandidates.isEmpty() ? null : evaluatedCandidates.get(0);

        return SpatialHuffCatchmentDto.builder()
                .algorithm("Huff Probabilistic Spatial Retail Gravity + Cannibalization Matrix + Weiszfeld Geodesic Median")
                .attractivenessExponentAlpha(safeAlpha)
                .distanceFrictionLambda(safeLambda)
                .activeStoresEvaluated(M)
                .urbanDemandZonesEvaluated(HCMC_URBAN_ZONES.size())
                .networkCurrentCapturedDailyCups(round2(totalCurrentCaptured))
                .weiszfeldGeodesicCentroidLat(weiszfeldCenter[0])
                .weiszfeldGeodesicCentroidLon(weiszfeldCenter[1])
                .optimalNextFlagshipSite(bestSite)
                .storeCatchments(storeMetrics)
                .candidateExpansionSites(evaluatedCandidates)
                .build();
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2.0 * EARTH_RADIUS_KM * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round6(double v) {
        return Math.round(v * 1_000_000.0) / 1_000_000.0;
    }
}
