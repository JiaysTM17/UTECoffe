package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ClarkeWrightFleetPlanDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Store;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.OrderType;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.ClarkeWrightFleetService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Capacitated Clarke-Wright Savings Vehicle Routing Problem (CVRP) for Multi-Courier Thermal Dispatch.
 *
 * Computes pairwise depot-return savings s_{ij} = d_{0i} + d_{0j} - d_{ij} across pending delivery orders,
 * iteratively merges exterior-endpoint sub-tours in descending savings order iff:
 *   1. Combined thermal-box load <= maxCupsPerRider, AND
 *   2. Estimated tour transit + handover duration <= maxSlaMinutes (preserving beverage temperature/freshness).
 */
@Service
public class ClarkeWrightFleetServiceImpl implements ClarkeWrightFleetService {

    private static final double URBAN_SPEED_KMH = 24.0;
    private static final int HANDOVER_MIN_PER_STOP = 3;
    private static final double URBAN_DETOUR_FACTOR = 1.28;

    private final StoreRepository storeRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public ClarkeWrightFleetServiceImpl(StoreRepository storeRepository,
                                        OrderRepository orderRepository,
                                        OrderItemRepository orderItemRepository) {
        this.storeRepository = storeRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public record DeliveryJob(String orderCode, double lat, double lon, int cups, double minsWaiting) {}

    public record FleetDispatchResult(
            List<List<Integer>> routes,
            List<Double> routeDistancesKm,
            double naiveRadialKm,
            double consolidatedKm
    ) {}

    /**
     * Exact parallel Clarke-Wright Savings VRP solver on jobs[0..n-1] anchored at depot (originLat, originLon).
     */
    public static FleetDispatchResult solveClarkeWrightCvrp(double originLat, double originLon,
                                                            List<DeliveryJob> jobs,
                                                            int maxCupsPerRider, int maxSlaMinutes) {
        int n = jobs != null ? jobs.size() : 0;
        if (n == 0) {
            return new FleetDispatchResult(List.of(), List.of(), 0.0, 0.0);
        }

        double[] d0 = new double[n];
        double[][] d = new double[n][n];
        double naiveKm = 0.0;

        for (int i = 0; i < n; i++) {
            DeliveryJob ji = jobs.get(i);
            d0[i] = RouteOptimizationServiceImpl.haversineKm(originLat, originLon, ji.lat(), ji.lon()) * URBAN_DETOUR_FACTOR;
            naiveKm += 2.0 * d0[i];
            for (int j = i + 1; j < n; j++) {
                DeliveryJob jj = jobs.get(j);
                double dist = RouteOptimizationServiceImpl.haversineKm(ji.lat(), ji.lon(), jj.lat(), jj.lon()) * URBAN_DETOUR_FACTOR;
                d[i][j] = dist;
                d[j][i] = dist;
            }
        }

        record SavingEdge(int i, int j, double saving) {}
        List<SavingEdge> savings = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                double s = d0[i] + d0[j] - d[i][j];
                if (s > 1e-6) {
                    savings.add(new SavingEdge(i, j, s));
                }
            }
        }
        savings.sort(Comparator.comparingDouble(SavingEdge::saving).reversed());

        // Initially each job i is in its own route r = i: [i]
        Map<Integer, LinkedList<Integer>> routeMap = new LinkedHashMap<>();
        int[] jobRoute = new int[n];
        for (int i = 0; i < n; i++) {
            LinkedList<Integer> list = new LinkedList<>();
            list.add(i);
            routeMap.put(i, list);
            jobRoute[i] = i;
        }

        for (SavingEdge edge : savings) {
            int riId = jobRoute[edge.i()];
            int rjId = jobRoute[edge.j()];
            if (riId == rjId) continue;

            LinkedList<Integer> rI = routeMap.get(riId);
            LinkedList<Integer> rJ = routeMap.get(rjId);
            if (rI == null || rJ == null) continue;

            // Both endpoints must be exterior nodes of their respective tours (head or tail)
            boolean iIsTail = rI.getLast() == edge.i();
            boolean iIsHead = rI.getFirst() == edge.i();
            boolean jIsHead = rJ.getFirst() == edge.j();
            boolean jIsTail = rJ.getLast() == edge.j();

            if (!((iIsTail || iIsHead) && (jIsHead || jIsTail))) continue;

            int mergedCups = 0;
            for (int node : rI) mergedCups += jobs.get(node).cups();
            for (int node : rJ) mergedCups += jobs.get(node).cups();
            if (mergedCups > maxCupsPerRider) continue;

            // Orient rI to end at edge.i and rJ to start at edge.j
            List<Integer> cand = new ArrayList<>(rI);
            if (iIsHead && !iIsTail) Collections.reverse(cand);
            List<Integer> tail = new ArrayList<>(rJ);
            if (jIsTail && !jIsHead) Collections.reverse(tail);
            cand.addAll(tail);

            double distKm = tourDistanceKm(cand, d0, d);
            double estMin = (distKm / URBAN_SPEED_KMH) * 60.0 + (cand.size() * HANDOVER_MIN_PER_STOP);
            if (estMin > maxSlaMinutes) continue;

            // Merge rJ into rI cleanly
            rI.clear();
            rI.addAll(cand);
            for (int node : tail) {
                jobRoute[node] = riId;
            }
            routeMap.remove(rjId);
        }

        List<List<Integer>> finalRoutes = new ArrayList<>();
        List<Double> routeDists = new ArrayList<>();
        double totalKm = 0.0;
        for (LinkedList<Integer> r : routeMap.values()) {
            List<Integer> copy = new ArrayList<>(r);
            double dist = tourDistanceKm(copy, d0, d);
            finalRoutes.add(copy);
            routeDists.add(dist);
            totalKm += dist;
        }
        return new FleetDispatchResult(finalRoutes, routeDists, naiveKm, totalKm);
    }

    private static double tourDistanceKm(List<Integer> tour, double[] d0, double[][] d) {
        if (tour.isEmpty()) return 0.0;
        double sum = d0[tour.get(0)];
        for (int k = 1; k < tour.size(); k++) {
            sum += d[tour.get(k - 1)][tour.get(k)];
        }
        sum += d0[tour.get(tour.size() - 1)];
        return sum;
    }

    @Override
    public ClarkeWrightFleetPlanDto optimizeFleetDispatch(Long storeId, int maxCupsPerRider, int maxSlaMinutes) {
        int safeCap = Math.max(4, Math.min(24, maxCupsPerRider));
        int safeSla = Math.max(15, Math.min(90, maxSlaMinutes));

        Store store = (storeRepository != null && storeId != null)
                ? storeRepository.findById(storeId).orElse(null)
                : null;
        if (store == null && storeRepository != null) {
            store = storeRepository.findByIsActiveTrue().stream().findFirst().orElse(null);
        }
        Long resolvedStoreId = store != null ? store.getId() : 1L;
        String storeName = store != null ? store.getName() : "UTECoffe Flagship Thủ Đức";
        double oLat = store != null && store.getLatitude() != null ? store.getLatitude() : 10.8514;
        double oLon = store != null && store.getLongitude() != null ? store.getLongitude() : 106.7720;

        List<DeliveryJob> jobs = new ArrayList<>();
        if (orderRepository != null) {
            List<Order> pendingDelivery = orderRepository.findByStoreIdAndStatusInOrderByCreatedAtAsc(
                    resolvedStoreId, List.of(OrderStatus.READY, OrderStatus.PREPARING, OrderStatus.CONFIRMED));
            if (pendingDelivery != null) {
                for (Order o : pendingDelivery) {
                    if (o == null || o.getOrderType() != OrderType.DELIVERY) continue;
                    int cups = 1;
                    if (orderItemRepository != null && o.getId() != null) {
                        List<OrderItem> items = orderItemRepository.findByOrderId(o.getId());
                        if (items != null && !items.isEmpty()) {
                            cups = items.stream().mapToInt(it -> it.getQuantity() != null ? it.getQuantity() : 1).sum();
                        }
                    }
                    double[] coords = RouteOptimizationServiceImpl.pseudoGeocode(o.getDeliveryAddress(), oLat, oLon);
                    jobs.add(new DeliveryJob(o.getOrderCode(), coords[0], coords[1], Math.max(1, cups), 4.0));
                }
            }
        }
        if (jobs.isEmpty()) {
            jobs = List.of(
                    new DeliveryJob("UTE-FLT-01", oLat + 0.012, oLon + 0.008, 3, 2.0),
                    new DeliveryJob("UTE-FLT-02", oLat + 0.014, oLon + 0.011, 2, 3.0),
                    new DeliveryJob("UTE-FLT-03", oLat - 0.016, oLon - 0.009, 4, 2.0),
                    new DeliveryJob("UTE-FLT-04", oLat - 0.019, oLon - 0.011, 3, 4.0),
                    new DeliveryJob("UTE-FLT-05", oLat + 0.005, oLon - 0.015, 2, 1.0)
            );
        }

        FleetDispatchResult res = solveClarkeWrightCvrp(oLat, oLon, jobs, safeCap, safeSla);

        List<ClarkeWrightFleetPlanDto.CourierRouteTour> tours = new ArrayList<>();
        for (int r = 0; r < res.routes().size(); r++) {
            List<Integer> seq = res.routes().get(r);
            double distKm = res.routeDistancesKm().get(r);
            int cupsLoaded = 0;
            List<String> codes = new ArrayList<>();
            for (int idx : seq) {
                cupsLoaded += jobs.get(idx).cups();
                codes.add(jobs.get(idx).orderCode());
            }
            int duration = Math.max(8, (int) Math.round((distKm / URBAN_SPEED_KMH) * 60.0 + seq.size() * HANDOVER_MIN_PER_STOP));
            double minFresh = RouteOptimizationServiceImpl.freshnessScore(duration + 4.0);

            tours.add(ClarkeWrightFleetPlanDto.CourierRouteTour.builder()
                    .riderIndex(r + 1)
                    .orderCount(seq.size())
                    .totalCupsLoaded(cupsLoaded)
                    .routeDistanceKm(round2(distKm))
                    .estimatedDurationMinutes(duration)
                    .minCupThermalFreshness(round1(minFresh))
                    .orderedOrderCodes(codes)
                    .routeSummary("Depot -> " + String.join(" -> ", codes) + " -> Depot")
                    .build());
        }

        double savedPct = res.naiveRadialKm() > 0
                ? Math.max(0.0, (res.naiveRadialKm() - res.consolidatedKm()) / res.naiveRadialKm() * 100.0)
                : 0.0;

        return ClarkeWrightFleetPlanDto.builder()
                .algorithm("Capacitated Clarke-Wright Savings VRP + SLA Time-Window Consolidation")
                .storeId(resolvedStoreId)
                .storeName(storeName)
                .pendingDeliveryOrders(jobs.size())
                .maxCupsPerThermalBox(safeCap)
                .slaWindowMinutes(safeSla)
                .ridersDispatched(tours.size())
                .naiveRadialDistanceKm(round2(res.naiveRadialKm()))
                .consolidatedFleetDistanceKm(round2(res.consolidatedKm()))
                .fleetSavingsPercent(round1(savedPct))
                .riderTours(tours)
                .build();
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
