package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MultiEchelonInventoryDto;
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
class MultiEchelonSafetyStockServiceImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private IngredientRepository ingredientRepository;
    @Mock
    private StoreInventoryRepository storeInventoryRepository;

    @InjectMocks
    private MultiEchelonSafetyStockServiceImpl service;

    @Test
    void optimizeClarkScarfEchelon_shouldBatchLoadInventoriesAndHandleNanZ() {
        Store s1 = Store.builder().id(1L).name("Q1").isActive(true).build();
        Store s2 = Store.builder().id(2L).name("Q3").isActive(true).build();
        Ingredient bean = Ingredient.builder().id(10L).name("Arabica").unit("kg")
                .currentCostPrice(new BigDecimal("300000")).build();
        StoreInventory inv1 = StoreInventory.builder().store(s1).ingredient(bean).safetyStock(new BigDecimal("20")).build();
        StoreInventory inv2 = StoreInventory.builder().store(s2).ingredient(bean).safetyStock(new BigDecimal("30")).build();

        when(storeRepository.findByIsActiveTrue()).thenReturn(List.of(s1, s2));
        when(ingredientRepository.findAll()).thenReturn(List.of(bean));
        when(storeInventoryRepository.findAllWithStoreAndIngredient()).thenReturn(List.of(inv1, inv2));

        MultiEchelonInventoryDto dto = service.optimizeClarkScarfEchelon(Double.NaN);

        assertEquals(2, dto.getActiveBranches());
        assertEquals(1, dto.getSkusOptimized());
        assertTrue(Double.isFinite(dto.getCapitalReductionPercent()));
        verify(storeInventoryRepository, times(1)).findAllWithStoreAndIngredient();
        verify(storeInventoryRepository, never()).findByStoreId(anyLong());
    }

    @Test
    void evaluateOptimalEchelonCut_shouldHandleNanAndNegativeInputsSafely() {
        var res = MultiEchelonSafetyStockServiceImpl.evaluateOptimalEchelonCut(
                3, 5, 2, Double.NaN, -100.0, Double.POSITIVE_INFINITY);
        assertEquals(0.0, res.gsmOptimalCost());
        assertEquals(0.0, res.naiveDecoupledCost());
    }
}
