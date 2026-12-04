package com.utecoffe.service.impl;

import com.utecoffe.dto.response.PerishableInventoryPlanDto;
import com.utecoffe.entity.Ingredient;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.IngredientRepository;
import com.utecoffe.repository.StoreInventoryRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.repository.SupplierRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PerishableInventoryRoutingServiceImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private StoreInventoryRepository storeInventoryRepository;
    @Mock
    private IngredientRepository ingredientRepository;
    @Mock
    private SupplierRepository supplierRepository;

    @InjectMocks
    private PerishableInventoryRoutingServiceImpl service;

    @Test
    void optimizePerishableReplenishment_shouldFallbackNonPositiveStoreIdAndSkipNullIngredients() {
        Store store = Store.builder().id(1L).name("UTECoffe Flagship").build();
        Ingredient milk = Ingredient.builder().id(10L).name("Sữa tươi thanh trùng").unit("ml")
                .minThreshold(BigDecimal.ZERO).currentCostPrice(new BigDecimal("35")).build();

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(storeInventoryRepository.findAll()).thenReturn(List.of());
        when(ingredientRepository.findAll()).thenReturn(Arrays.asList(null, milk));
        when(supplierRepository.findAll()).thenReturn(List.of());

        PerishableInventoryPlanDto plan = service.optimizePerishableReplenishment(-5L);

        assertEquals(1L, plan.getStoreId());
        assertEquals(1, plan.getTotalIngredientsEvaluated());
        verify(storeRepository, times(1)).findById(1L);
        verify(storeRepository, never()).findById(-5L);
    }

    @Test
    void staticFormulas_shouldReturnFiniteValuesForNanAndInfinity() {
        assertEquals(100.0, PerishableInventoryRoutingServiceImpl.computeWeibullSurvivalPercent(Double.NaN, 5.0, 2.0));
        assertTrue(Double.isFinite(PerishableInventoryRoutingServiceImpl.computeWeibullSurvivalPercent(Double.POSITIVE_INFINITY, Double.NaN, Double.NaN)));
        assertEquals(85.0, PerishableInventoryRoutingServiceImpl.computeCoffeeDegassingCuppingScore(Double.NaN));
        assertEquals(0.0, PerishableInventoryRoutingServiceImpl.computePerishableEoq(Double.NaN, 100.0, 10.0, 5.0));
    }
}
