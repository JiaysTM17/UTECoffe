package com.utecoffe.service.impl;

import com.utecoffe.dto.response.RoasteryLotSizingPlanDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.StoreInventory;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoasteryBatchSchedulingServiceImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private StoreInventoryRepository storeInventoryRepository;
    @Mock
    private IngredientRepository ingredientRepository;

    @InjectMocks
    private RoasteryBatchSchedulingServiceImpl service;

    @Test
    void optimizeRoasteryLotSizing_shouldBatchLoadInventoriesAndHandleNanCapacity() {
        Store s1 = Store.builder().id(1L).name("Q1").isActive(true).build();
        Store s2 = Store.builder().id(2L).name("Q3").isActive(true).build();
        Ingredient bean = Ingredient.builder().id(10L).name("Arabica Cầu Đất").unit("kg").build();
        StoreInventory inv1 = StoreInventory.builder().store(s1).ingredient(bean)
                .currentStock(new BigDecimal("10")).safetyStock(new BigDecimal("5")).build();

        when(storeRepository.findByIsActiveTrue()).thenReturn(List.of(s1, s2));
        when(ingredientRepository.findAll()).thenReturn(List.of(bean));
        when(storeInventoryRepository.findAllWithStoreAndIngredient()).thenReturn(List.of(inv1));

        RoasteryLotSizingPlanDto plan = service.optimizeRoasteryLotSizing(7, Double.NaN);

        assertEquals(7, plan.getPlanningHorizonDays());
        assertEquals(120.0, plan.getMaxDailyDrumCapacityKg());
        verify(storeInventoryRepository, times(1)).findAllWithStoreAndIngredient();
        verify(storeInventoryRepository, never()).findByStoreId(anyLong());
    }

    @Test
    void staticSolvers_shouldHandleNullAndNanInputsSafely() {
        var ww = RoasteryBatchSchedulingServiceImpl.solveWagnerWhitin(
                new double[]{Double.NaN, 12.0, -5.0}, Double.NaN, Double.NaN, Double.NaN);
        assertEquals(3, ww.batchQuantitiesKg().length);
        assertTrue(Double.isFinite(ww.totalOptimalCostVnd()));

        double[] emptyAlloc = RoasteryBatchSchedulingServiceImpl.allocateByKktWaterFilling(null, null, 10.0);
        assertEquals(0, emptyAlloc.length);

        double[] nanAlloc = RoasteryBatchSchedulingServiceImpl.allocateByKktWaterFilling(
                new double[]{Double.NaN, 5.0}, new double[]{Double.NaN, 2.0}, 20.0);
        assertEquals(2, nanAlloc.length);
        assertTrue(Double.isFinite(nanAlloc[0]) && Double.isFinite(nanAlloc[1]));
    }
}
