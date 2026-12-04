package com.utecoffe.service.impl;

import com.utecoffe.dto.response.GrinderHopperPlanDto;
import com.utecoffe.entity.Category;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Product;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.ProductRepository;
import com.utecoffe.repository.StoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BeanHopperSlottingServiceImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private BeanHopperSlottingServiceImpl service;

    @Test
    void optimizeGrinderHoppers_shouldUseStoreScopedOrderItemsAndJoinFetchCategories() {
        Store store = Store.builder().id(2L).name("UTECoffe Q3").build();
        Category cat = Category.builder().id(1L).slug("ca-phe").name("Cà phê").build();
        Product esp = Product.builder().id(10L).name("Espresso").category(cat).isAvailable(true).build();
        OrderItem item = OrderItem.builder().product(esp).quantity(12).build();

        when(storeRepository.findById(2L)).thenReturn(Optional.of(store));
        when(orderItemRepository.findNonCancelledByStoreId(2L)).thenReturn(List.of(item));
        when(productRepository.findAvailableWithCategory()).thenReturn(List.of(esp));

        GrinderHopperPlanDto plan = service.optimizeGrinderHoppers(2L, 3);

        assertEquals(2L, plan.getStoreId());
        assertEquals(3, plan.getSelectedHoppers().size());
        verify(orderItemRepository, never()).findAll();
        verify(productRepository, never()).findByIsAvailableTrue();
    }

    @Test
    void solveTeitzBartPMedian_shouldHandleNullInputsSafely() {
        var sol = BeanHopperSlottingServiceImpl.solveTeitzBartPMedian(null, null, 3);
        assertTrue(sol.selectedLotIndices().isEmpty());
        assertEquals(0.0, sol.optimalLoss());
    }
}
