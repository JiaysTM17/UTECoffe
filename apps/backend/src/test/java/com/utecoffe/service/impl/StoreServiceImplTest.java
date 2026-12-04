package com.utecoffe.service.impl;

import com.utecoffe.dto.response.StoreDistanceDto;
import com.utecoffe.dto.response.StoreOperatingStatusDto;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.repository.StoreTableRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StoreServiceImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private StoreTableRepository storeTableRepository;
    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private StoreServiceImpl storeService;

    @Test
    void getStoreById_shouldRejectNullOrNonPositiveId() {
        assertThrows(IllegalArgumentException.class, () -> storeService.getStoreById(null));
        assertThrows(IllegalArgumentException.class, () -> storeService.getStoreById(0L));
        verify(storeRepository, never()).findById(any());
    }

    @Test
    void findNearestStoresWithDistance_shouldHandleAntipodalCoordsAndFormatWithDot() {
        Store antipodeStore = Store.builder().id(1L).name("Antipode")
                .latitude(-10.7769).longitude(-73.2991).isActive(true).build();
        when(storeRepository.findByIsActiveTrue()).thenReturn(List.of(antipodeStore));

        List<StoreDistanceDto> res = storeService.findNearestStoresWithDistance(10.7769, 106.7009);
        assertEquals(1, res.size());
        assertTrue(Double.isFinite(res.get(0).getDistanceKm()));
        assertTrue(res.get(0).getFormattedDistance().contains("."));
    }

    @Test
    void getStoreOperatingStatus_shouldUseCountQueryWithoutLoadingOrderEntities() {
        Store store = Store.builder().id(1L).name("UTECoffe").isActive(true)
                .openingTime("07:00").closingTime("22:30").build();
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(orderRepository.countByStoreIdAndStatusIn(eq(1L), anyList())).thenReturn(9L);
        when(storeTableRepository.findByStoreIdAndIsActiveTrue(1L)).thenReturn(List.of());

        StoreOperatingStatusDto status = storeService.getStoreOperatingStatus(1L);
        assertEquals(9, status.getActiveKdsQueueCount());
        assertEquals("HIGH", status.getRushLevel());
        verify(orderRepository, never()).findByStoreIdAndStatusInOrderByCreatedAtAsc(anyLong(), anyList());
    }
}
