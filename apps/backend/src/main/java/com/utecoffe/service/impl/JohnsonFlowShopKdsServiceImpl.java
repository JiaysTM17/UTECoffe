package com.utecoffe.service.impl;

import com.utecoffe.dto.response.FlowShopMakespanPlanDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Store;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.JohnsonFlowShopKdsService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Exact O(N log N) Johnson's 2-Machine Flow-Shop Makespan Scheduling Algorithm
 * for UTECoffe Barista KDS Pipeline:
 *   Stage 1 (M1): Grinder Dose + Espresso / Tea Extraction & Cold Brew Pouring
 *   Stage 2 (M2): Milk Microfoam Steaming, Signature Layering, Whipped Salt-Cream & Cup Garnish
 *
 * Johnson's Rule guarantees the strictly minimum makespan C_max across all N! permutations:
 *   Partition jobs where p_{1j} <= p_{2j} (sorted ascending by p_{1j} at head of sequence)
 *   before jobs where p_{1j} > p_{2j} (sorted descending by p_{2j} at tail of sequence).
 */
@Service
public class JohnsonFlowShopKdsServiceImpl implements JohnsonFlowShopKdsService {

    private final StoreRepository storeRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public JohnsonFlowShopKdsServiceImpl(StoreRepository storeRepository,
                                         OrderRepository orderRepository,
                                         OrderItemRepository orderItemRepository) {
        this.storeRepository = storeRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public record FlowJob(Long orderId, String orderCode, int stage1Sec, int stage2Sec, String summary) {}

    public record FlowSimResult(
            List<FlowJob> orderedJobs,
            int totalMakespanSec,
            int totalStage2IdleSec,
            int[] stage1CompletionSec,
            int[] stage2CompletionSec,
            int[] stage2IdleBeforeSec
    ) {}

    /**
     * Exact O(N log N) Johnson's Rule permutation solver + deterministic Flow-Shop timeline simulator.
     */
    public static FlowSimResult solveJohnsonOptimalSequence(List<FlowJob> jobs) {
        if (jobs == null || jobs.isEmpty()) {
            return new FlowSimResult(List.of(), 0, 0, new int[0], new int[0], new int[0]);
        }

        List<FlowJob> frontGroup = new ArrayList<>();
        List<FlowJob> backGroup = new ArrayList<>();
        for (FlowJob job : jobs) {
            if (job.stage1Sec() <= job.stage2Sec()) {
                frontGroup.add(job);
            } else {
                backGroup.add(job);
            }
        }

        // Front group: Shortest Stage-1 processing time first
        frontGroup.sort(Comparator.comparingInt(FlowJob::stage1Sec)
                .thenComparingInt(FlowJob::stage2Sec));
        // Back group: Longest Stage-2 processing time first (places short finish tails last)
        backGroup.sort(Comparator.comparingInt(FlowJob::stage2Sec).reversed()
                .thenComparingInt(FlowJob::stage1Sec));

        List<FlowJob> johnsonOrder = new ArrayList<>(jobs.size());
        johnsonOrder.addAll(frontGroup);
        johnsonOrder.addAll(backGroup);

        return simulateFlowShopTimeline(johnsonOrder);
    }

    public static FlowSimResult simulateFlowShopTimeline(List<FlowJob> orderedJobs) {
        int n = orderedJobs.size();
        int[] c1 = new int[n];
        int[] c2 = new int[n];
        int[] idle2 = new int[n];
        int totalIdle2 = 0;

        int m1End = 0;
        int m2End = 0;
        for (int i = 0; i < n; i++) {
            FlowJob job = orderedJobs.get(i);
            m1End += Math.max(1, job.stage1Sec());
            int m2Start = Math.max(m1End, m2End);
            int idle = Math.max(0, m1End - m2End);
            m2End = m2Start + Math.max(1, job.stage2Sec());
            c1[i] = m1End;
            c2[i] = m2End;
            idle2[i] = idle;
            totalIdle2 += idle;
        }
        return new FlowSimResult(orderedJobs, m2End, totalIdle2, c1, c2, idle2);
    }

    @Override
    public FlowShopMakespanPlanDto optimizeBaristaFlowShop(Long storeId) {
        Store store = (storeRepository != null && storeId != null)
                ? storeRepository.findById(storeId).orElse(null)
                : null;
        if (store == null && storeRepository != null) {
            store = storeRepository.findByIsActiveTrue().stream().findFirst().orElse(null);
        }
        Long resolvedStoreId = store != null ? store.getId() : 1L;
        String storeName = store != null ? store.getName() : "UTECoffe Flagship Thủ Đức";

        List<Order> activeQueue = orderRepository != null
                ? orderRepository.findByStoreIdAndStatusInOrderByCreatedAtAsc(
                        resolvedStoreId, List.of(OrderStatus.CONFIRMED, OrderStatus.PREPARING))
                : List.of();

        List<FlowJob> jobs = new ArrayList<>();
        if (activeQueue != null) {
            for (Order o : activeQueue) {
                if (o == null) continue;
                int s1 = 0;
                int s2 = 0;
                int itemCount = 0;
                if (orderItemRepository != null && o.getId() != null) {
                    List<OrderItem> items = orderItemRepository.findByOrderId(o.getId());
                    if (items != null) {
                        for (OrderItem oi : items) {
                            if (oi == null || oi.getProduct() == null) continue;
                            int qty = oi.getQuantity() != null ? Math.max(1, oi.getQuantity()) : 1;
                            itemCount += qty;
                            String name = oi.getProduct().getName() != null ? oi.getProduct().getName().toLowerCase(Locale.ROOT) : "";
                            if (name.contains("pour") || name.contains("v60") || name.contains("geisha")) {
                                s1 += 150 * qty;
                                s2 += 35 * qty;
                            } else if (name.contains("croissant") || name.contains("bánh") || name.contains("cheesecake")) {
                                s1 += 25 * qty;
                                s2 += 55 * qty;
                            } else if (name.contains("muối") || name.contains("trứng") || name.contains("macchiato") || name.contains("kem")) {
                                s1 += 55 * qty;
                                s2 += 120 * qty;
                            } else {
                                s1 += 60 * qty;
                                s2 += 65 * qty;
                            }
                        }
                    }
                }
                if (itemCount == 0) {
                    s1 = 70;
                    s2 = 65;
                    itemCount = 1;
                }
                jobs.add(new FlowJob(o.getId(), o.getOrderCode(), s1, s2, itemCount + " món (" + o.getOrderType() + ")"));
            }
        }

        if (jobs.isEmpty()) {
            jobs = List.of(
                    new FlowJob(901L, "KDS-FLOW-01", 180, 40, "Pour-Over V60 Geisha"),
                    new FlowJob(902L, "KDS-FLOW-02", 45, 130, "Cà Phê Muối Kem Mặn"),
                    new FlowJob(903L, "KDS-FLOW-03", 120, 75, "Espresso Tonic + Croissant"),
                    new FlowJob(904L, "KDS-FLOW-04", 35, 110, "Trà Oolong Macchiato")
            );
        }

        FlowSimResult fifoRes = simulateFlowShopTimeline(jobs);
        FlowSimResult optRes = solveJohnsonOptimalSequence(jobs);

        List<FlowShopMakespanPlanDto.ScheduledFlowTicket> seq = new ArrayList<>();
        for (int i = 0; i < optRes.orderedJobs().size(); i++) {
            FlowJob job = optRes.orderedJobs().get(i);
            seq.add(FlowShopMakespanPlanDto.ScheduledFlowTicket.builder()
                    .sequenceOrder(i + 1)
                    .orderId(job.orderId())
                    .orderCode(job.orderCode())
                    .stage1ExtractionSeconds(job.stage1Sec())
                    .stage2FinishingSeconds(job.stage2Sec())
                    .stage1CompletionSeconds(optRes.stage1CompletionSec()[i])
                    .stage2CompletionSeconds(optRes.stage2CompletionSec()[i])
                    .stage2IdleBeforeTicketSeconds(optRes.stage2IdleBeforeSec()[i])
                    .stationSummary(job.summary())
                    .build());
        }

        int savedSec = Math.max(0, fifoRes.totalMakespanSec() - optRes.totalMakespanSec());
        double idleSavedPct = fifoRes.totalStage2IdleSec() > 0
                ? Math.max(0.0, (fifoRes.totalStage2IdleSec() - optRes.totalStage2IdleSec()) * 100.0 / fifoRes.totalStage2IdleSec())
                : 0.0;

        return FlowShopMakespanPlanDto.builder()
                .algorithm("Johnson's Exact O(N log N) Two-Stage Barista Flow-Shop Makespan Minimizer")
                .storeId(resolvedStoreId)
                .storeName(storeName)
                .activeTicketsCount(jobs.size())
                .johnsonOptimalMakespanSeconds(optRes.totalMakespanSec())
                .fifoBaselineMakespanSeconds(fifoRes.totalMakespanSec())
                .makespanReductionSeconds(savedSec)
                .stage2IdleTimeSavedPercent(Math.round(idleSavedPct * 10.0) / 10.0)
                .optimalSequence(seq)
                .build();
    }
}
