package com.utecoffe.service.impl;

import com.utecoffe.dto.response.ColdChainPackingPlanDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ColdChainBinPackingServiceImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private StoreInventoryRepository storeInventoryRepository;
    @Mock
    private IngredientRepository ingredientRepository;

    @InjectMocks
    private ColdChainBinPackingServiceImpl service;

    @Test
    void optimizeColdStorageAndShowcase_shouldIgnoreNonPositiveStoreIdAndSkipNullIngredients() {
        Store active = Store.builder().id(2L).name("UTECoffe Q3").isActive(true).build();
        Ingredient ing = Ingredient.builder().id(5L).name(null).build();

        when(storeRepository.findByIsActiveTrue()).thenReturn(List.of(active));
        when(storeInventoryRepository.findByStoreId(2L)).thenReturn(List.of());
        when(ingredientRepository.findAll()).thenReturn(Arrays.asList(null, ing));

        ColdChainPackingPlanDto plan = service.optimizeColdStorageAndShowcase(-1L);

        assertEquals(2L, plan.getStoreId());
        assertEquals(1, plan.getTotalItemsPacked());
        verify(storeRepository, never()).findById(anyLong());
    }

    @Test
    void staticBinPackingHelpers_shouldHandleNullInputsAndNullThermalZones() {
        assertTrue(ColdChainBinPackingServiceImpl.packBestFitDecreasing(null, 100).isEmpty());
        assertEquals(0, ColdChainBinPackingServiceImpl.countFirstFitUnsortedBins(null, 100));

        var bins = ColdChainBinPackingServiceImpl.packBestFitDecreasing(
                Arrays.asList(null, new ColdChainBinPackingServiceImpl.ColdItem("Item", null, 30)), 100);
        assertEquals(1, bins.size());
        assertEquals("AMBIENT_DRY_STORAGE", bins.get(0).thermalZone());
    }
}
