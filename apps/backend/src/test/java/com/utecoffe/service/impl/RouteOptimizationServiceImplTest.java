package com.utecoffe.service.impl;

import com.utecoffe.dto.response.DeliveryRoutePlanDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Store;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.enums.OrderType;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.service.RouteOptimizationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RouteOptimizationServiceImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private RouteOptimizationServiceImpl routeOptimizationService;

    @Test
    void planStoreDeliveryRoute_shouldBatchOrderItemsAndHandleNullStoreCoords() {
        Store store = Store.builder().id(1L).name("UTECoffe Q1").latitude(null).longitude(null).build();
        Order o1 = Order.builder().id(101L).orderCode("UTE-101").orderType(OrderType.DELIVERY).status(OrderStatus.READY).deliveryAddress("12 Le Loi, Q1").build();
        Order o2 = Order.builder().id(102L).orderCode("UTE-102").orderType(OrderType.DELIVERY).status(OrderStatus.READY).deliveryAddress("45 Nguyen Hue, Q1").build();
        OrderItem i1 = OrderItem.builder().order(o1).quantity(3).build();
        OrderItem i2 = OrderItem.builder().order(o2).quantity(2).build();

        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(orderRepository.findByStoreIdAndStatusInOrderByCreatedAtAsc(eq(1L), anyList()))
                .thenReturn(List.of(o1, o2));
        when(orderItemRepository.findByOrderIdIn(List.of(101L, 102L)))
                .thenReturn(List.of(i1, i2));

        DeliveryRoutePlanDto plan = routeOptimizationService.planStoreDeliveryRoute(1L);

        assertNotNull(plan);
        assertEquals(2, plan.getStops().size());
        assertTrue(Double.isFinite(plan.getOriginLat()) && Double.isFinite(plan.getOriginLon()));
        verify(orderItemRepository, times(1)).findByOrderIdIn(List.of(101L, 102L));
        verify(orderItemRepository, never()).findByOrderId(anyLong());
    }

    @Test
    void optimizeRoute_shouldFallbackSafelyOnNanOriginCoordinates() {
        List<RouteOptimizationService.RouteStopInput> stops = List.of(
                new RouteOptimizationService.RouteStopInput(1L, "UTE-1", "A", "0901", "10 Vo Van Ngan", 10.850, 106.771, 2, 5)
        );
        DeliveryRoutePlanDto plan = routeOptimizationService.optimizeRoute(
                1L, "UTECoffe", Double.NaN, Double.POSITIVE_INFINITY, stops);

        assertTrue(Double.isFinite(plan.getOriginLat()) && Double.isFinite(plan.getOriginLon()));
        assertTrue(Double.isFinite(plan.getOptimizedDistanceKm()));
    }
}
