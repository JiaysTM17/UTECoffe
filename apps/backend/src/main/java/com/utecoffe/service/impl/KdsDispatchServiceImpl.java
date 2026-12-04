package com.utecoffe.service.impl;

import com.utecoffe.dto.response.KdsPriorityOrderDto;
import com.utecoffe.entity.LoyaltyCard;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.User;
import com.utecoffe.enums.OrderType;
import com.utecoffe.repository.LoyaltyCardRepository;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.service.KdsDispatchService;
import com.utecoffe.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class KdsDispatchServiceImpl implements KdsDispatchService {

    private static final Logger log = LoggerFactory.getLogger(KdsDispatchServiceImpl.class);

    private final OrderService orderService;
    private final OrderItemRepository orderItemRepository;
    private final LoyaltyCardRepository loyaltyCardRepository;
    private static final int ACTIVE_BARISTAS_PER_STATION = 2;

    @Autowired
    public KdsDispatchServiceImpl(OrderService orderService,
                                 OrderItemRepository orderItemRepository,
                                 LoyaltyCardRepository loyaltyCardRepository) {
        this.orderService = orderService;
        this.orderItemRepository = orderItemRepository;
        this.loyaltyCardRepository = loyaltyCardRepository;
    }

    @Override
    public List<KdsPriorityOrderDto> getOptimizedQueue(Long storeId) {
        List<Order> activeOrders = orderService.getKdsOrdersForStore(storeId);
        if (activeOrders.isEmpty()) {
            return Collections.emptyList();
        }

        List<KdsPriorityOrderDto> priorityList = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        // Batch-preload OrderItems & LoyaltyCards in 2 queries to eliminate 2N+1 polling overhead
        List<Long> orderIds = activeOrders.stream()
                .map(Order::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, List<OrderItem>> itemsByOrderId = new HashMap<>();
        if (!orderIds.isEmpty()) {
            List<OrderItem> batchItems = orderItemRepository.findByOrderIdIn(orderIds);
            if (batchItems != null) {
                for (OrderItem it : batchItems) {
                    if (it != null && it.getOrder() != null && it.getOrder().getId() != null) {
                        itemsByOrderId.computeIfAbsent(it.getOrder().getId(), k -> new ArrayList<>()).add(it);
                    }
                }
            }
        }

        Set<Long> userIds = new LinkedHashSet<>();
        for (Order o : activeOrders) {
            if (o.getUser() != null && o.getUser().getId() != null) {
                userIds.add(o.getUser().getId());
            }
        }
        Map<Long, LoyaltyCard> cardByUserId = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<LoyaltyCard> batchCards = loyaltyCardRepository.findByUserIdIn(userIds);
            if (batchCards != null) {
                for (LoyaltyCard lc : batchCards) {
                    if (lc != null && lc.getUser() != null && lc.getUser().getId() != null) {
                        cardByUserId.put(lc.getUser().getId(), lc);
                    }
                }
            }
        }

        for (Order order : activeOrders) {
            long waitingMins = 0;
            if (order.getCreatedAt() != null) {
                waitingMins = Math.max(0, Duration.between(order.getCreatedAt(), now).toMinutes());
            }

            String tier = "GUEST";
            double tierPoints = 0.0;
            User user = order.getUser();
            if (user != null) {
                LoyaltyCard card = cardByUserId.get(user.getId());
                if (card == null) {
                    card = loyaltyCardRepository.findByUserId(user.getId()).orElse(null);
                }
                if (card != null && card.getTier() != null) {
                    tier = card.getTier().name();
                    switch (tier) {
                        case "DIAMOND" -> tierPoints = 35.0;
                        case "GOLD" -> tierPoints = 20.0;
                        case "SILVER" -> tierPoints = 10.0;
                        default -> tierPoints = 3.0;
                    }
                }
            }

            double typePoints = 5.0;
            if (order.getOrderType() == OrderType.DINE_IN) {
                typePoints = 15.0;
            } else if (order.getOrderType() == OrderType.TAKE_AWAY) {
                typePoints = 10.0;
            }

            double waitPoints = waitingMins * 3.5;

            int totalPrepSeconds = 0;
            String dominantStation = "ESPRESSO_BAR";
            List<OrderItem> items = itemsByOrderId.get(order.getId());
            if (items == null) {
                items = orderItemRepository.findByOrderId(order.getId());
            }
            if (items == null) {
                items = Collections.emptyList();
            }
            int itemCount = items.size();

            if (!items.isEmpty()) {
                boolean hasPourOver = false;
                boolean hasBeverage = false;
                boolean hasPastry = false;

                for (OrderItem item : items) {
                    String pName = (item.getProduct() != null && item.getProduct().getName() != null)
                            ? item.getProduct().getName().toLowerCase()
                            : "";
                    int qty = item.getQuantity() != null ? item.getQuantity() : 1;

                    if (pName.contains("pour over") || pName.contains("v60") || pName.contains("chemex")) {
                        totalPrepSeconds += 240 * qty;
                        hasPourOver = true;
                    } else if (pName.contains("bánh") || pName.contains("croissant") || pName.contains("tiramisu")
                            || pName.contains("tart") || pName.contains("cheesecake") || pName.contains("mousse")
                            || pName.contains("danish") || pName.contains("canele")) {
                        totalPrepSeconds += 60 * qty;
                        hasPastry = true;
                    } else if (pName.contains("cold brew")) {
                        totalPrepSeconds += 35 * qty;
                        hasBeverage = true;
                    } else if (pName.contains("latte") || pName.contains("cappuccino") || pName.contains("espresso")) {
                        totalPrepSeconds += 90 * qty;
                        hasBeverage = true;
                    } else {
                        totalPrepSeconds += 75 * qty;
                        hasBeverage = true;
                    }
                }

                if (hasPourOver) {
                    dominantStation = "POUR_OVER_BAR";
                } else if (hasBeverage) {
                    dominantStation = "ESPRESSO_BAR";
                } else if (hasPastry) {
                    dominantStation = "PASTRIES";
                }
            } else {
                totalPrepSeconds = 120;
            }

            double priorityScore = waitPoints + tierPoints + typePoints;
            priorityScore = Math.round(priorityScore * 10.0) / 10.0;

            String priorityLevel;
            String reason;
            if (tierPoints >= 20.0 || waitingMins >= 10) {
                priorityLevel = "URGENT_VIP";
                reason = "Khách hàng " + tier + " / Chờ " + waitingMins + "p -> Cần ưu tiên làm ngay";
            } else if (order.getOrderType() == OrderType.DINE_IN || waitingMins >= 5) {
                priorityLevel = "HIGH_DINE_IN";
                reason = "Đơn tại bàn / Chờ " + waitingMins + "p -> Chuẩn bị phục vụ nóng";
            } else {
                priorityLevel = "STANDARD";
                reason = "Hàng đợi điều phối chuẩn theo thời gian tiếp nhận";
            }

            priorityList.add(KdsPriorityOrderDto.builder()
                    .orderId(order.getId())
                    .orderCode(order.getOrderCode())
                    .customerName(order.getRecipientName() != null ? order.getRecipientName() : "Khách UTECoffe")
                    .customerPhone(order.getRecipientPhone())
                    .customerTier(tier)
                    .orderType(order.getOrderType())
                    .createdAt(order.getCreatedAt())
                    .waitingMinutes(waitingMins)
                    .itemCount(itemCount)
                    .priorityScore(priorityScore)
                    .estimatedPrepSeconds(totalPrepSeconds)
                    .priorityLevel(priorityLevel)
                    .priorityReason(reason)
                    .recommendedStation(dominantStation)
                    .build());
        }

        priorityList.sort(Comparator.comparingDouble(KdsPriorityOrderDto::getPriorityScore).reversed());

        // Parallel Multi-Station Barista Min-Heap Scheduling (Earliest-Available-Barista per Station)
        Map<String, PriorityQueue<Integer>> stationServerHeaps = new HashMap<>();
        stationServerHeaps.put("ESPRESSO_BAR", new PriorityQueue<>(List.of(0, 0))); // 2 active espresso baristas
        stationServerHeaps.put("POUR_OVER_BAR", new PriorityQueue<>(List.of(0)));   // 1 master pour-over brewer
        stationServerHeaps.put("PASTRIES", new PriorityQueue<>(List.of(0)));        // 1 pastry plating server

        for (KdsPriorityOrderDto item : priorityList) {
            String station = item.getRecommendedStation();
            PriorityQueue<Integer> heap = stationServerHeaps.computeIfAbsent(
                    station != null ? station : "ESPRESSO_BAR",
                    k -> new PriorityQueue<>(List.of(0)));
            int earliestAvailableSec = heap.isEmpty() ? 0 : heap.poll();
            int finishSec = earliestAvailableSec + Math.max(30, item.getEstimatedPrepSeconds());
            heap.offer(finishSec);

            int etaMinutes = (int) Math.ceil(finishSec / 60.0);
            item.setEstimatedWaitEtaMinutes(Math.max(1, etaMinutes));
        }

        return priorityList;
    }

    @Override
    public com.utecoffe.dto.response.StationWorkloadSummaryDto getStationWorkloadSummary(Long storeId) {
        List<KdsPriorityOrderDto> queue = getOptimizedQueue(storeId);

        Map<String, com.utecoffe.dto.response.StationWorkloadSummaryDto.StationDetail> stationMap = new LinkedHashMap<>();
        stationMap.put("ESPRESSO_BAR", com.utecoffe.dto.response.StationWorkloadSummaryDto.StationDetail.builder()
                .stationName("Quầy Espresso & Cà Phê Pha Máy")
                .ticketCount(0)
                .estimatedSeconds(0)
                .activeBaristas(2)
                .status("OPTIMAL")
                .build());

        stationMap.put("POUR_OVER_BAR", com.utecoffe.dto.response.StationWorkloadSummaryDto.StationDetail.builder()
                .stationName("Quầy Pour-Over & Cà Phê Di Sản")
                .ticketCount(0)
                .estimatedSeconds(0)
                .activeBaristas(1)
                .status("OPTIMAL")
                .build());

        stationMap.put("PASTRIES", com.utecoffe.dto.response.StationWorkloadSummaryDto.StationDetail.builder()
                .stationName("Quầy Bánh Nướng & Tráng Miệng")
                .ticketCount(0)
                .estimatedSeconds(0)
                .activeBaristas(1)
                .status("OPTIMAL")
                .build());

        int totalSeconds = 0;
        for (KdsPriorityOrderDto item : queue) {
            String stationKey = item.getRecommendedStation();
            if (!stationMap.containsKey(stationKey)) {
                stationKey = "ESPRESSO_BAR";
            }
            var detail = stationMap.get(stationKey);
            detail.setTicketCount(detail.getTicketCount() + 1);
            detail.setEstimatedSeconds(detail.getEstimatedSeconds() + item.getEstimatedPrepSeconds());
            totalSeconds += item.getEstimatedPrepSeconds();
        }

        String bottleneck = "ESPRESSO_BAR";
        double maxEffectiveClearSeconds = -1.0;
        int maxSeconds = 0;

        for (Map.Entry<String, com.utecoffe.dto.response.StationWorkloadSummaryDto.StationDetail> entry : stationMap.entrySet()) {
            var detail = entry.getValue();
            int secs = detail.getEstimatedSeconds();
            int servers = Math.max(1, detail.getActiveBaristas());
            double effectiveClearSec = (double) secs / servers;

            if (effectiveClearSec > 600) {
                detail.setStatus("CONGESTED");
            } else if (effectiveClearSec > 300) {
                detail.setStatus("BUSY");
            } else {
                detail.setStatus("OPTIMAL");
            }

            if (effectiveClearSec > maxEffectiveClearSeconds) {
                maxEffectiveClearSeconds = effectiveClearSec;
                maxSeconds = (int) Math.round(effectiveClearSec);
                bottleneck = entry.getKey();
            }
        }

        String recommendation;
        if (queue.isEmpty()) {
            recommendation = "Toàn bộ quầy đang ở trạng thái sẵn sàng đón khách mới.";
        } else if (maxSeconds > 900) {
            var bottleDetail = stationMap.get(bottleneck);
            recommendation = "CẢNH BÁO TẢI CAO: " + bottleDetail.getStationName() + " đang có hàng đợi kéo dài (~" + (maxSeconds / 60) + " phút). Đề xuất điều phối thêm 1 Barista sang hỗ trợ.";
        } else if (maxSeconds > 480) {
            var bottleDetail = stationMap.get(bottleneck);
            recommendation = "LƯỢNG KHÁCH ĐÔNG: " + bottleDetail.getStationName() + " nhịp độ pha chế đang tăng nhanh. Barista giữ vững quy chuẩn SOP.";
        } else {
            recommendation = "Tốc độ phục vụ chuẩn mực, thời gian chờ bình quân dưới 5 phút.";
        }

        return com.utecoffe.dto.response.StationWorkloadSummaryDto.builder()
                .storeId(storeId)
                .totalActiveOrders(queue.size())
                .totalPendingSeconds(totalSeconds)
                .stationBreakdown(stationMap)
                .bottleneckStation(bottleneck)
                .dispatchRecommendation(recommendation)
                .build();
    }

    @Override
    public com.utecoffe.dto.response.KdsSlaEscalationDto getKdsSlaStatus(Long storeId) {
        List<KdsPriorityOrderDto> queue = getOptimizedQueue(storeId);

        int total = queue.size();
        int normalCount = 0;
        int warningCount = 0;
        int breachedCount = 0;

        List<com.utecoffe.dto.response.KdsSlaEscalationDto.KdsTicketSlaDetail> ticketDetails = new ArrayList<>();

        for (KdsPriorityOrderDto item : queue) {
            int threshold = 12; // default dine-in
            if (item.getOrderType() == OrderType.TAKE_AWAY) {
                threshold = 8;
            } else if (item.getOrderType() == OrderType.DELIVERY) {
                threshold = 10;
            }

            if ("DIAMOND".equals(item.getCustomerTier()) || "GOLD".equals(item.getCustomerTier())) {
                threshold = Math.min(threshold, 8);
            }

            long wait = item.getWaitingMinutes();
            boolean breached = (wait >= threshold);
            String urgency;
            String action;

            if (breached) {
                breachedCount++;
                urgency = "CRITICAL_RUSH";
                action = "LỆNH HỎA TỐC: Đã vượt ngưỡng SLA (" + wait + "/" + threshold + "p). Dừng chuẩn bị đơn thường, dồn Barista ưu tiên ra món này ngay!";
            } else if (wait >= (threshold * 0.7)) {
                warningCount++;
                urgency = "SLA_WARNING";
                action = "CẢNH BÁO TIẾN ĐỘ: Sắp chạm trần thời gian phục vụ (" + wait + "/" + threshold + "p). Barista chuẩn bị ly & chiết xuất.";
            } else {
                normalCount++;
                urgency = "NORMAL";
                action = "Tiến độ phục vụ trong ngưỡng tiêu chuẩn (" + wait + "/" + threshold + "p).";
            }

            ticketDetails.add(com.utecoffe.dto.response.KdsSlaEscalationDto.KdsTicketSlaDetail.builder()
                    .orderId(item.getOrderId())
                    .orderCode(item.getOrderCode())
                    .customerName(item.getCustomerName())
                    .customerTier(item.getCustomerTier())
                    .orderType(item.getOrderType())
                    .totalItems(item.getItemCount())
                    .waitingMinutes(wait)
                    .slaThresholdMinutes(threshold)
                    .isSlaBreached(breached)
                    .urgencyStatus(urgency)
                    .expediteAction(action)
                    .build());
        }

        double adherence = (total > 0)
                ? Math.round(((double) (total - breachedCount) / total) * 1000.0) / 10.0
                : 100.0;

        return com.utecoffe.dto.response.KdsSlaEscalationDto.builder()
                .storeId(storeId)
                .totalActiveTickets(total)
                .normalTicketsCount(normalCount)
                .warningTicketsCount(warningCount)
                .breachedTicketsCount(breachedCount)
                .slaAdherenceRatePercent(adherence)
                .tickets(ticketDetails)
                .build();
    }
}
