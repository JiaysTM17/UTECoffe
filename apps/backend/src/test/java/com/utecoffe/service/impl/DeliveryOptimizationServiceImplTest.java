package com.utecoffe.service.impl;

import com.utecoffe.dto.response.DeliveryOptimizationDto;
import com.utecoffe.entity.Store;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeliveryOptimizationServiceImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private DeliveryOptimizationServiceImpl deliveryService;

    @Test
    void calculateDeliveryEstimate_shouldUseCountQueryAndGuardNanAndOutOfRangeCoords() {
        Store store = Store.builder().id(1L).name("UTECoffe").latitude(10.8504).longitude(106.7719).build();
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(orderRepository.countByStoreIdAndStatusIn(eq(1L), anyList())).thenReturn(6L);

        DeliveryOptimizationDto dto = deliveryService.calculateDeliveryEstimate(
                -1L, Double.NaN, 999.0, "10 Vo Van Ngan");

        assertEquals(6, dto.getActiveBaristaQueueSize());
        assertTrue(Double.isFinite(dto.getDistanceKm()));
        assertTrue(dto.getDestinationLat() >= -90.0 && dto.getDestinationLat() <= 90.0);
        assertTrue(dto.getDestinationLon() >= -180.0 && dto.getDestinationLon() <= 180.0);
        verify(orderRepository, never()).findByStoreIdAndStatusInOrderByCreatedAtAsc(anyLong(), anyList());
    }

    @Test
    void calculateDeliveryEstimateForOrder_shouldRejectInvalidOrderId() {
        assertThrows(IllegalArgumentException.class, () -> deliveryService.calculateDeliveryEstimateForOrder(null));
        assertThrows(IllegalArgumentException.class, () -> deliveryService.calculateDeliveryEstimateForOrder(0L));
        verify(orderRepository, never()).findById(any());
    }
}
