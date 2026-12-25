package com.utecoffe.service.impl;

import com.utecoffe.entity.*;
import com.utecoffe.enums.InventoryTransactionType;
import com.utecoffe.repository.*;
import com.utecoffe.service.InventoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class InventoryServiceImpl implements InventoryService {

    @Autowired
    private StoreInventoryRepository storeInventoryRepository;

    @Autowired
    private InventoryLogRepository inventoryLogRepository;

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired(required = false)
    private StoreRepository storeRepository;

    /** Computes recipe volume multiplier by cup size (S/default = 1.0x, M = 1.15x, L = 1.30x). */
    public static BigDecimal resolveSizeVolumeMultiplier(ProductSize size) {
        if (size == null || size.getSizeName() == null) {
            return BigDecimal.ONE;
        }
        String s = size.getSizeName().trim().toUpperCase();
        if (s.equals("L") || s.startsWith("L ") || s.startsWith("SIZE L") || s.contains("(LARGE)") || s.contains("(VENTI)")) {
            return BigDecimal.valueOf(1.30);
        }
        if (s.equals("M") || s.startsWith("M ") || s.startsWith("SIZE M") || s.contains("(GRANDE)")) {
            return BigDecimal.valueOf(1.15);
        }
        return BigDecimal.ONE;
    }

    private static final class IngredientDemand {
        final Ingredient ingredient;
        BigDecimal totalNeeded;

        IngredientDemand(Ingredient ingredient, BigDecimal totalNeeded) {
            this.ingredient = ingredient;
            this.totalNeeded = totalNeeded;
        }
    }

    /**
     * Aggregates cumulative ingredient demand across all items of an order,
     * batch-loading recipes in one query (avoiding N+1) and sorted in ascending ingredientId order.
     */
    private TreeMap<Long, IngredientDemand> aggregateOrderIngredientDemands(Order order) {
        TreeMap<Long, IngredientDemand> demands = new TreeMap<>();
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        if (items == null || items.isEmpty()) {
            return demands;
        }
        List<Long> productIds = items.stream()
                .map(OrderItem::getProduct)
                .filter(p -> p != null && p.getId() != null)
                .map(Product::getId)
                .distinct()
                .toList();
        Map<Long, List<Recipe>> recipesByProductId = new java.util.HashMap<>();
        if (!productIds.isEmpty()) {
            List<Recipe> batchRecipes = recipeRepository.findByProductIdIn(productIds);
            if (batchRecipes != null) {
                for (Recipe r : batchRecipes) {
                    if (r != null && r.getProduct() != null && r.getProduct().getId() != null) {
                        recipesByProductId.computeIfAbsent(r.getProduct().getId(), k -> new java.util.ArrayList<>()).add(r);
                    }
                }
            }
        }
        for (OrderItem item : items) {
            if (item == null || item.getProduct() == null || item.getProduct().getId() == null) continue;
            BigDecimal sizeMult = resolveSizeVolumeMultiplier(item.getProductSize());
            List<Recipe> recipes = recipesByProductId.get(item.getProduct().getId());
            if (recipes == null) {
                recipes = recipeRepository.findByProductId(item.getProduct().getId());
            }
            if (recipes == null) continue;
            for (Recipe recipe : recipes) {
                if (recipe == null || recipe.getIngredient() == null || recipe.getQuantityRequired() == null) continue;
                Long ingId = recipe.getIngredient().getId();
                if (ingId == null) continue;
                BigDecimal needed = recipe.getQuantityRequired()
                        .multiply(BigDecimal.valueOf(item.getQuantity() != null ? item.getQuantity() : 1))
                        .multiply(sizeMult);
                demands.compute(ingId, (k, existing) -> {
                    if (existing == null) {
                        return new IngredientDemand(recipe.getIngredient(), needed);
                    }
                    existing.totalNeeded = existing.totalNeeded.add(needed);
                    return existing;
                });
            }
        }
        return demands;
    }

    @Override
    public boolean verifyStockForOrder(Order order) {
        if (order == null || order.getId() == null || order.getStore() == null || order.getStore().getId() == null) {
            return true;
        }
        TreeMap<Long, IngredientDemand> demands = aggregateOrderIngredientDemands(order);
        for (Map.Entry<Long, IngredientDemand> entry : demands.entrySet()) {
            IngredientDemand demand = entry.getValue();
            StoreInventory inventory = storeInventoryRepository
                    .findByStoreIdAndIngredientId(order.getStore().getId(), entry.getKey())
                    .orElse(null);
            if (inventory == null || inventory.getCurrentStock() == null
                    || inventory.getCurrentStock().compareTo(demand.totalNeeded) < 0) {
                return false;
            }
        }
        return true;
    }

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(InventoryServiceImpl.class);

    @Override
    @Transactional
    public void deductStockForOrder(Order order) {
        if (order == null || order.getId() == null || order.getStore() == null || order.getStore().getId() == null) {
            return;
        }

        // Idempotency check: Do not deduct multiple times for the same order
        if (inventoryLogRepository.existsByReferenceOrderIdAndTransactionType(order.getId(), InventoryTransactionType.EXPORT_ORDER)) {
            log.info("Stock already deducted for order #{}, skipping duplicate deduction.", order.getOrderCode());
            return;
        }

        // Lock StoreInventory rows in canonical ascending ingredientId order to prevent deadlocks
        TreeMap<Long, IngredientDemand> demands = aggregateOrderIngredientDemands(order);
        for (Map.Entry<Long, IngredientDemand> entry : demands.entrySet()) {
            Long ingId = entry.getKey();
            IngredientDemand demand = entry.getValue();
            BigDecimal needed = demand.totalNeeded;

            StoreInventory inventory = storeInventoryRepository
                    .findWithLockByStoreIdAndIngredientId(order.getStore().getId(), ingId)
                    .or(() -> storeInventoryRepository.findByStoreIdAndIngredientId(order.getStore().getId(), ingId))
                    .orElse(null);

            if (inventory != null) {
                BigDecimal current = inventory.getCurrentStock() != null ? inventory.getCurrentStock() : BigDecimal.ZERO;
                // Never drive physical stock negative: deduct only what is actually on hand
                BigDecimal actualDeducted = needed.min(current.max(BigDecimal.ZERO));
                if (actualDeducted.compareTo(needed) < 0) {
                    log.warn("Insufficient stock for ingredient {} in store {}: needed {}, available {}",
                            demand.ingredient.getName(), order.getStore().getName(), needed, current);
                }
                inventory.setCurrentStock(current.subtract(actualDeducted));
                storeInventoryRepository.save(inventory);

                InventoryLog invLog = InventoryLog.builder()
                        .store(order.getStore())
                        .ingredient(demand.ingredient)
                        .quantityChange(actualDeducted.negate())
                        .transactionType(InventoryTransactionType.EXPORT_ORDER)
                        .referenceOrderId(order.getId())
                        .note("Tự động trừ nguyên liệu cho đơn hàng #" + order.getOrderCode())
                        .build();
                inventoryLogRepository.save(invLog);
            }
        }
    }

    @Override
    @Transactional
    public void restoreStockForOrder(Order order) {
        if (order == null || order.getId() == null || order.getStore() == null || order.getStore().getId() == null) {
            return;
        }

        // Only restore if stock was previously deducted
        boolean wasDeducted = inventoryLogRepository.existsByReferenceOrderIdAndTransactionType(
                order.getId(), InventoryTransactionType.EXPORT_ORDER);
        if (!wasDeducted) {
            log.info("No stock deduction recorded for order #{}, skipping stock restore.", order.getOrderCode());
            return;
        }

        // Check if already restored
        boolean alreadyRestored = inventoryLogRepository.existsByReferenceOrderIdAndTransactionType(
                order.getId(), InventoryTransactionType.ADJUSTMENT);
        if (alreadyRestored) {
            log.info("Stock already restored for order #{}, skipping duplicate restore.", order.getOrderCode());
            return;
        }

        // Preferred path: replay the exact ledger entries with pessimistic write lock against concurrent deductions
        List<InventoryLog> exportLogs = inventoryLogRepository.findByReferenceOrderIdAndTransactionType(
                order.getId(), InventoryTransactionType.EXPORT_ORDER);
        if (exportLogs != null && !exportLogs.isEmpty()) {
            exportLogs.stream()
                    .filter(exp -> exp.getIngredient() != null && exp.getIngredient().getId() != null && exp.getQuantityChange() != null)
                    .sorted(Comparator.comparing(exp -> exp.getIngredient().getId()))
                    .forEach(exp -> {
                        BigDecimal restoreQty = exp.getQuantityChange().abs();
                        if (restoreQty.signum() == 0) return;
                        StoreInventory inventory = storeInventoryRepository
                                .findWithLockByStoreIdAndIngredientId(order.getStore().getId(), exp.getIngredient().getId())
                                .or(() -> storeInventoryRepository.findByStoreIdAndIngredientId(order.getStore().getId(), exp.getIngredient().getId()))
                                .orElse(null);
                        if (inventory == null) return;
                        BigDecimal cur = inventory.getCurrentStock() != null ? inventory.getCurrentStock() : BigDecimal.ZERO;
                        inventory.setCurrentStock(cur.add(restoreQty));
                        storeInventoryRepository.save(inventory);
                        inventoryLogRepository.save(InventoryLog.builder()
                                .store(order.getStore())
                                .ingredient(exp.getIngredient())
                                .quantityChange(restoreQty)
                                .transactionType(InventoryTransactionType.ADJUSTMENT)
                                .referenceOrderId(order.getId())
                                .note("Hoàn trả nguyên liệu do đơn hàng #" + order.getOrderCode() + " bị hủy")
                                .build());
                    });
            log.info("Successfully restored inventory ingredients for cancelled order #{}", order.getOrderCode());
            return;
        }

        // Lock in canonical ascending ingredientId order in fallback path as well to guarantee deadlock safety
        TreeMap<Long, IngredientDemand> demands = aggregateOrderIngredientDemands(order);
        for (Map.Entry<Long, IngredientDemand> entry : demands.entrySet()) {
            Long ingId = entry.getKey();
            IngredientDemand demand = entry.getValue();
            BigDecimal restoreQty = demand.totalNeeded;
            StoreInventory inventory = storeInventoryRepository
                    .findWithLockByStoreIdAndIngredientId(order.getStore().getId(), ingId)
                    .or(() -> storeInventoryRepository.findByStoreIdAndIngredientId(order.getStore().getId(), ingId))
                    .orElse(null);

            if (inventory != null) {
                BigDecimal cur = inventory.getCurrentStock() != null ? inventory.getCurrentStock() : BigDecimal.ZERO;
                inventory.setCurrentStock(cur.add(restoreQty));
                storeInventoryRepository.save(inventory);

                InventoryLog invLog = InventoryLog.builder()
                        .store(order.getStore())
                        .ingredient(demand.ingredient)
                        .quantityChange(restoreQty)
                        .transactionType(InventoryTransactionType.ADJUSTMENT)
                        .referenceOrderId(order.getId())
                        .note("Hoàn trả nguyên liệu do đơn hàng #" + order.getOrderCode() + " bị hủy")
                        .build();
                inventoryLogRepository.save(invLog);
            }
        }
        log.info("Successfully restored inventory ingredients for cancelled order #{}", order.getOrderCode());
    }

    @Override
    public List<StoreInventory> getLowStockAlerts(Long storeId) {
        return storeInventoryRepository.findLowStockAlerts(storeId);
    }

    @Override
    public com.utecoffe.dto.response.InventoryHealthDto getStoreInventoryHealth(Long storeId) {
        String storeName = "Toàn Hệ Thống UTECoffe";
        if (storeId != null && storeId > 0 && storeRepository != null) {
            var storeOpt = storeRepository.findById(storeId);
            if (storeOpt.isPresent()) storeName = storeOpt.get().getName();
        }

        List<StoreInventory> inventories = (storeId != null && storeId > 0)
                ? storeInventoryRepository.findByStoreId(storeId)
                : storeInventoryRepository.findAll();

        int total = inventories.size();
        int healthy = 0;
        int low = 0;
        int critical = 0;
        int outOfStock = 0;

        List<com.utecoffe.dto.response.InventoryHealthDto.UrgentRestockItemDto> urgentItems = new java.util.ArrayList<>();

        for (StoreInventory inv : inventories) {
            BigDecimal cur = (inv.getCurrentStock() != null) ? inv.getCurrentStock() : BigDecimal.ZERO;
            BigDecimal safe = (inv.getSafetyStock() != null) ? inv.getSafetyStock() : BigDecimal.valueOf(100);
            BigDecimal minThresh = (inv.getIngredient() != null && inv.getIngredient().getMinThreshold() != null)
                    ? inv.getIngredient().getMinThreshold()
                    : safe.multiply(BigDecimal.valueOf(1.5));

            Ingredient ing = inv.getIngredient();
            String ingName = (ing != null) ? ing.getName() : "Nguyên liệu #" + inv.getId();
            String sku = (ing != null) ? ing.getSku() : "SKU-" + inv.getId();
            String unit = (ing != null && ing.getUnit() != null) ? ing.getUnit() : "đơn vị";

            if (cur.compareTo(BigDecimal.ZERO) <= 0) {
                outOfStock++;
                BigDecimal suggested = safe.multiply(BigDecimal.valueOf(3));
                urgentItems.add(com.utecoffe.dto.response.InventoryHealthDto.UrgentRestockItemDto.builder()
                        .ingredientId(ing != null ? ing.getId() : null)
                        .ingredientName(ingName)
                        .sku(sku)
                        .unit(unit)
                        .currentStock(cur)
                        .safetyStock(safe)
                        .suggestedOrderQuantity(suggested)
                        .urgencyLevel("OUT_OF_STOCK")
                        .build());
            } else if (cur.compareTo(safe) <= 0) {
                critical++;
                BigDecimal suggested = safe.multiply(BigDecimal.valueOf(2.5)).subtract(cur);
                urgentItems.add(com.utecoffe.dto.response.InventoryHealthDto.UrgentRestockItemDto.builder()
                        .ingredientId(ing != null ? ing.getId() : null)
                        .ingredientName(ingName)
                        .sku(sku)
                        .unit(unit)
                        .currentStock(cur)
                        .safetyStock(safe)
                        .suggestedOrderQuantity(suggested)
                        .urgencyLevel("CRITICAL")
                        .build());
            } else if (cur.compareTo(minThresh) <= 0) {
                low++;
                BigDecimal suggested = minThresh.multiply(BigDecimal.valueOf(2)).subtract(cur);
                urgentItems.add(com.utecoffe.dto.response.InventoryHealthDto.UrgentRestockItemDto.builder()
                        .ingredientId(ing != null ? ing.getId() : null)
                        .ingredientName(ingName)
                        .sku(sku)
                        .unit(unit)
                        .currentStock(cur)
                        .safetyStock(safe)
                        .suggestedOrderQuantity(suggested)
                        .urgencyLevel("LOW")
                        .build());
            } else {
                healthy++;
            }
        }

        double healthScore = (total > 0)
                ? Math.round(((double) healthy / total) * 1000.0) / 10.0
                : 100.0;

        String verdict;
        if (healthScore >= 85.0) {
            verdict = "KHO HÀNG AN TOÀN: Chuỗi cung ứng vận hành tối ưu, nguồn nguyên liệu dồi dào sẵn sàng cho giờ cao điểm.";
        } else if (healthScore >= 60.0) {
            verdict = "CẢNH BÁO TỒN KHO: Một số nguyên liệu hạt hoặc sữa tươi chạm ngưỡng đặt hàng lại, cần tạo đơn mua PO sớm.";
        } else {
            verdict = "NGUY CƠ ĐỨT GÃY: Tồn kho chạm đáy an toàn, khuyến nghị cấp bách phát lệnh nhập nguyên liệu hỏa tốc.";
        }

        return com.utecoffe.dto.response.InventoryHealthDto.builder()
                .storeId(storeId)
                .storeName(storeName)
                .totalIngredientsTracked(total)
                .healthyStockCount(healthy)
                .lowStockCount(low)
                .criticalStockCount(critical)
                .outOfStockCount(outOfStock)
                .healthScorePercent(healthScore)
                .healthVerdict(verdict)
                .urgentRestockItems(urgentItems)
                .build();
    }
}
