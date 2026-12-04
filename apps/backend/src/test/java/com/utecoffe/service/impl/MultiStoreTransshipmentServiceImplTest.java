package com.utecoffe.service.impl;

import com.utecoffe.dto.response.MultiStoreTransshipmentPlanDto;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MultiStoreTransshipmentServiceImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private StoreInventoryRepository storeInventoryRepository;
    @Mock
    private IngredientRepository ingredientRepository;

    @InjectMocks
    private MultiStoreTransshipmentServiceImpl service;

    @Test
    void optimizeLateralTransshipments_shouldUseJoinFetchAndGuardZeroSafetyAndNanCoords() {
        Store s1 = Store.builder().id(1L).name("Q1").latitude(Double.NaN).longitude(106.7009).isActive(true).build();
        Store s2 = Store.builder().id(2L).name("Q3").latitude(10.7800).longitude(106.6900).isActive(true).build();
        Ingredient bean = Ingredient.builder().id(10L).name("Arabica Cầu Đất").unit("g").build();

        // s1 has safetyStock=0 -> falls back to 200, so cur=250 is NOT drained (250 <= 200*1.5)
        StoreInventory inv1 = StoreInventory.builder().store(s1).ingredient(bean)
                .currentStock(new BigDecimal("250")).safetyStock(BigDecimal.ZERO).build();
        StoreInventory inv2 = StoreInventory.builder().store(s2).ingredient(bean)
                .currentStock(new BigDecimal("50")).safetyStock(new BigDecimal("200")).build();

        when(storeRepository.findByIsActiveTrue()).thenReturn(List.of(s1, s2));
        when(storeInventoryRepository.findAllWithStoreAndIngredient()).thenReturn(List.of(inv1, inv2));

        MultiStoreTransshipmentPlanDto plan = service.optimizeLateralTransshipments();

        assertEquals(1, plan.getTotalIngredientsBalanced());
        assertEquals(0, plan.getLateralTransferCount());
        assertEquals(1, plan.getEmergencyDepotFallbackCount());
        verify(storeInventoryRepository, never()).findAll();
    }

    @Test
    void solveVogelsApproximation_shouldReturnEmptyOnEmptyInputs() {
        double[][] res = MultiStoreTransshipmentServiceImpl.solveVogelsApproximation(new double[0], new double[0], new double[0][0]);
        assertEquals(0, res.length);
    }
}
