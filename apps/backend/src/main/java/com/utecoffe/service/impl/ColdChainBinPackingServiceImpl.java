package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ColdChainPackingPlanDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.ColdChainBinPackingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Thermal-Zone Constrained Best-Fit Decreasing (BFD) 1D Bin Packing Algorithm
 * for UTECoffe Back-Bar Chiller & Pastry Display Case Shelf Allocation.
 *
 * Groups cold-chain ingredients into strict thermal compatibility zones:
 *   - CHILLED_DAIRY_2_4C (Fresh milk, mascarpone cheese, cream -> 2-4°C strict hygiene shelf)
 *   - FROZEN_PASTRY_MINUS_18C (Croissant butter blocks, gelato -> -18°C freezer)
 *   - AMBIENT_DRY_STORAGE (Roasted specialty coffee beans, tea leaves -> 20°C humidity-controlled dry rack)
 * Within each thermal zone, packs shelf-volume units into fixed-capacity shelf bins using BFD (tightest remaining slack)
 * achieving the classical asymptotic bound <= (11/9) OPT + 6/9 while eliminating cross-contamination.
 */
@Service
public class ColdChainBinPackingServiceImpl implements ColdChainBinPackingService {

    private static final int SHELF_CAPACITY_UNITS = 100;

    private final StoreRepository storeRepository;
    private final StoreInventoryRepository storeInventoryRepository;
    private final IngredientRepository ingredientRepository;

    public ColdChainBinPackingServiceImpl(StoreRepository storeRepository,
                                          StoreInventoryRepository storeInventoryRepository,
                                          IngredientRepository ingredientRepository) {
        this.storeRepository = storeRepository;
        this.storeInventoryRepository = storeInventoryRepository;
        this.ingredientRepository = ingredientRepository;
    }

    public record ColdItem(String name, String thermalZone, int volumeUnits) {}

    public record BinResult(String thermalZone, int capacity, int used, List<String> itemNames) {}

    /**
     * Packs items grouped by thermalZone using Best-Fit Decreasing (minimizing leftover shelf slack).
     */
    public static List<BinResult> packBestFitDecreasing(List<ColdItem> items, int binCapacity) {
        if (items == null || items.isEmpty()) {
            return Collections.emptyList();
        }
        int cap = Math.max(20, binCapacity);
        Map<String, List<ColdItem>> byZone = new LinkedHashMap<>();
        for (ColdItem it : items) {
            if (it == null) continue;
            String zone = (it.thermalZone() != null && !it.thermalZone().isBlank())
                    ? it.thermalZone() : "AMBIENT_DRY_STORAGE";
            byZone.computeIfAbsent(zone, k -> new ArrayList<>()).add(it);
        }

        List<BinResult> allBins = new ArrayList<>();
        for (var entry : byZone.entrySet()) {
            String zone = entry.getKey();
            List<ColdItem> zoneItems = new ArrayList<>(entry.getValue());
            zoneItems.sort(Comparator.comparingInt(ColdItem::volumeUnits).reversed());

            List<Integer> remainingCap = new ArrayList<>();
            List<List<String>> binNames = new ArrayList<>();

            for (ColdItem it : zoneItems) {
                int vol = Math.min(cap, Math.max(5, it.volumeUnits()));
                int bestIdx = -1;
                int minSlack = Integer.MAX_VALUE;
                for (int b = 0; b < remainingCap.size(); b++) {
                    int rem = remainingCap.get(b);
                    if (rem >= vol && (rem - vol) < minSlack) {
                        minSlack = rem - vol;
                        bestIdx = b;
                    }
                }
                if (bestIdx >= 0) {
                    remainingCap.set(bestIdx, remainingCap.get(bestIdx) - vol);
                    binNames.get(bestIdx).add(it.name() + " (" + vol + "u)");
                } else {
                    remainingCap.add(cap - vol);
                    List<String> names = new ArrayList<>();
                    names.add(it.name() + " (" + vol + "u)");
                    binNames.add(names);
                }
            }

            for (int b = 0; b < remainingCap.size(); b++) {
                allBins.add(new BinResult(zone, cap, cap - remainingCap.get(b), binNames.get(b)));
            }
        }
        return allBins;
    }

    /**
     * Unsorted First-Fit baseline to quantify BFD shelf consolidation savings.
     */
    public static int countFirstFitUnsortedBins(List<ColdItem> items, int binCapacity) {
        if (items == null || items.isEmpty()) {
            return 0;
        }
        int cap = Math.max(20, binCapacity);
        Map<String, List<ColdItem>> byZone = new LinkedHashMap<>();
        for (ColdItem it : items) {
            if (it == null) continue;
            String zone = (it.thermalZone() != null && !it.thermalZone().isBlank())
                    ? it.thermalZone() : "AMBIENT_DRY_STORAGE";
            byZone.computeIfAbsent(zone, k -> new ArrayList<>()).add(it);
        }

        int count = 0;
        for (List<ColdItem> zoneItems : byZone.values()) {
            List<Integer> remCap = new ArrayList<>();
            for (ColdItem it : zoneItems) {
                int vol = Math.min(cap, Math.max(5, it.volumeUnits()));
                boolean placed = false;
                for (int b = 0; b < remCap.size(); b++) {
                    if (remCap.get(b) >= vol) {
                        remCap.set(b, remCap.get(b) - vol);
                        placed = true;
                        break;
                    }
                }
                if (!placed) remCap.add(cap - vol);
            }
            count += remCap.size();
        }
        return count;
    }

    @Override
    @Transactional(readOnly = true)
    public ColdChainPackingPlanDto optimizeColdStorageAndShowcase(Long storeId) {
        Store store = (storeRepository != null && storeId != null && storeId > 0)
                ? storeRepository.findById(storeId).orElse(null)
                : null;
        if (store == null && storeRepository != null) {
            store = storeRepository.findByIsActiveTrue().stream().findFirst().orElse(null);
        }
        Long resolvedStoreId = store != null ? store.getId() : 1L;
        String storeName = store != null ? store.getName() : "UTECoffe Flagship Thủ Đức";

        List<ColdItem> items = new ArrayList<>();
        if (storeInventoryRepository != null) {
            List<StoreInventory> invs = storeInventoryRepository.findByStoreId(resolvedStoreId);
            if (invs != null) {
                for (StoreInventory inv : invs) {
                    if (inv == null || inv.getIngredient() == null) continue;
                    Ingredient ing = inv.getIngredient();
                    String ingName = ing.getName() != null ? ing.getName() : "Nguyên liệu UTECoffe";
                    double stock = (inv.getCurrentStock() != null && inv.getCurrentStock().doubleValue() > 0)
                            ? inv.getCurrentStock().doubleValue() : 20.0;
                    int units = (int) Math.max(12, Math.min(85, Math.round(stock / 150.0)));
                    items.add(new ColdItem(ingName, classifyThermalZone(ingName), units));
                }
            }
        }
        if (items.isEmpty() && ingredientRepository != null) {
            List<Ingredient> allIng = ingredientRepository.findAll();
            if (allIng != null) {
                for (int i = 0; i < allIng.size(); i++) {
                    Ingredient ing = allIng.get(i);
                    if (ing == null) continue;
                    String ingName = ing.getName() != null ? ing.getName() : "Nguyên liệu #" + (i + 1);
                    int units = 22 + ((i * 19) % 48);
                    items.add(new ColdItem(ingName, classifyThermalZone(ingName), units));
                }
            }
        }
        if (items.isEmpty()) {
            items = List.of(
                    new ColdItem("Sữa Tươi Thanh Trùng Dalat Milk", "CHILLED_DAIRY_2_4C", 45),
                    new ColdItem("Kem Phô Mai Mascarpone", "CHILLED_DAIRY_2_4C", 32),
                    new ColdItem("Sữa Yến Mạch Oatly Barista", "CHILLED_DAIRY_2_4C", 38),
                    new ColdItem("Bơ Pháp Elle & Vire Lạnh", "FROZEN_PASTRY_MINUS_18C", 54),
                    new ColdItem("Gelato Vani Madagascar", "FROZEN_PASTRY_MINUS_18C", 48),
                    new ColdItem("Hạt Arabica Cầu Đất Valve N2", "AMBIENT_DRY_STORAGE", 60),
                    new ColdItem("Trà Oolong Lâm Đồng Hút Chân Không", "AMBIENT_DRY_STORAGE", 42)
            );
        }

        List<BinResult> packed = packBestFitDecreasing(items, SHELF_CAPACITY_UNITS);
        int ffCount = countFirstFitUnsortedBins(items, SHELF_CAPACITY_UNITS);

        List<ColdChainPackingPlanDto.ChillerShelfBin> shelves = new ArrayList<>();
        double utilSum = 0.0;
        for (int i = 0; i < packed.size(); i++) {
            BinResult br = packed.get(i);
            double util = Math.round((br.used() * 1000.0 / br.capacity())) / 10.0;
            utilSum += util;
            shelves.add(ColdChainPackingPlanDto.ChillerShelfBin.builder()
                    .shelfId(String.format("SHELF-%02d", i + 1))
                    .thermalZone(br.thermalZone())
                    .capacityUnits(br.capacity())
                    .usedUnits(br.used())
                    .utilizationPercent(util)
                    .packedIngredientNames(br.itemNames())
                    .build());
        }

        return ColdChainPackingPlanDto.builder()
                .algorithm("Thermal-Zone Segregated Best-Fit Decreasing (BFD) Cold-Chain Bin Packing")
                .storeId(resolvedStoreId)
                .storeName(storeName)
                .totalItemsPacked(items.size())
                .binsActivatedCount(shelves.size())
                .averageThermalSpaceUtilizationPercent(shelves.isEmpty() ? 0.0 : Math.round((utilSum / shelves.size()) * 10.0) / 10.0)
                .firstFitBaselineBinsCount(ffCount)
                .chillerShelvesSaved(Math.max(0, ffCount - shelves.size()))
                .chillerShelves(shelves)
                .build();
    }

    public static String classifyThermalZone(String name) {
        String lower = name != null ? name.toLowerCase(Locale.ROOT) : "";
        if (lower.contains("bơ") || lower.contains("gelato") || lower.contains("kem tươi") || lower.contains("frozen")) {
            return "FROZEN_PASTRY_MINUS_18C";
        }
        if (lower.contains("sữa") || lower.contains("milk") || lower.contains("oat") || lower.contains("phô mai") || lower.contains("cheese") || lower.contains("cam")) {
            return "CHILLED_DAIRY_2_4C";
        }
        return "AMBIENT_DRY_STORAGE";
    }
}
