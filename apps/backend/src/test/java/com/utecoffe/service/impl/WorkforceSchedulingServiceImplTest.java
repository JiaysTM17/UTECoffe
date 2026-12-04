package com.utecoffe.service.impl;

import com.utecoffe.dto.response.WorkforceSchedulePlanDto;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.OrderItem;
import com.utecoffe.entity.Product;
import com.utecoffe.entity.Store;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderItemRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.StoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkforceSchedulingServiceImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private WorkforceSchedulingServiceImpl workforceService;

    @Test
    void optimizeStoreShiftRoster_shouldUseStoreScopedQueriesWithoutFullTableScan() {
        Store store = Store.builder().id(2L).name("UTECoffe Q3").build();
        Order o1 = Order.builder().id(101L).store(store).status(OrderStatus.COMPLETED)
                .createdAt(LocalDateTime.now().minusHours(2)).build();
        Product esp = Product.builder().id(1L).name("Espresso").build();
        OrderItem item = OrderItem.builder().order(o1).product(esp).quantity(3).build();

        when(storeRepository.findById(2L)).thenReturn(Optional.of(store));
        when(orderRepository.findNonCancelledByStoreId(2L)).thenReturn(List.of(o1));
        when(orderItemRepository.findByOrderIdIn(List.of(101L))).thenReturn(List.of(item));

        WorkforceSchedulePlanDto plan = workforceService.optimizeStoreShiftRoster(2L, Double.NaN, Double.POSITIVE_INFINITY);

        assertEquals(4, plan.getShiftBlocks().size());
        assertEquals(5.0, plan.getTargetSlaMinutes());
        assertEquals(0.10, plan.getMaxWaitProbabilityAllowed());
        verify(orderRepository, never()).findAll();
        verify(orderItemRepository, never()).findAll();
    }

    @Test
    void solveMinServersForSla_shouldHandleNanAndExactRhoBoundary() {
        var nanRes = WorkforceSchedulingServiceImpl.solveMinServersForSla(Double.NaN, 0.5, 5.0, 0.10);
        assertEquals(1, nanRes.servers());
        assertEquals(0.0, nanRes.rho());

        // lambda/mu = 0.88 * 2 = 1.76 -> ceil(1.76 / 0.88) = 2 servers (not 3)
        var exactRes = WorkforceSchedulingServiceImpl.solveMinServersForSla(0.88 * 2 * 0.5, 0.5, 60.0, 0.99);
        assertEquals(2, exactRes.servers());
    }
}
