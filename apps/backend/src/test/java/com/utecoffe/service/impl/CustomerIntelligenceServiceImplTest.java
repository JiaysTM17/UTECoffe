package com.utecoffe.service.impl;

import com.utecoffe.dto.response.CustomerIntelligenceSummaryDto;
import com.utecoffe.entity.LoyaltyCard;
import com.utecoffe.entity.Order;
import com.utecoffe.entity.User;
import com.utecoffe.enums.LoyaltyTier;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.LoyaltyCardRepository;
import com.utecoffe.repository.OrderRepository;
import com.utecoffe.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerIntelligenceServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private LoyaltyCardRepository loyaltyCardRepository;

    @InjectMocks
    private CustomerIntelligenceServiceImpl customerIntelligenceService;

    @Test
    void analyzeCustomerSegments_shouldEliminate3NPlus1AndHandleNullCreatedAt() {
        User u1 = User.builder().id(1L).fullName("An").email("an@utecoffe.vn").build();
        User u2 = User.builder().id(2L).fullName("Binh").email("binh@utecoffe.vn").build();

        Order o1 = Order.builder().id(10L).user(u1).status(OrderStatus.COMPLETED)
                .finalAmount(new BigDecimal("900000")).createdAt(LocalDateTime.now().minusDays(2)).build();
        Order o2NullDate = Order.builder().id(11L).user(u1).status(OrderStatus.COMPLETED)
                .finalAmount(new BigDecimal("200000")).createdAt(null).build();

        LoyaltyCard c1 = LoyaltyCard.builder().id(100L).user(u1).tier(LoyaltyTier.GOLD).build();

        when(userRepository.findAll()).thenReturn(List.of(u1, u2));
        when(orderRepository.findByUserIdInAndStatus(List.of(1L, 2L), OrderStatus.COMPLETED))
                .thenReturn(List.of(o1, o2NullDate));
        when(loyaltyCardRepository.findByUserIdIn(List.of(1L, 2L)))
                .thenReturn(List.of(c1));

        CustomerIntelligenceSummaryDto summary = customerIntelligenceService.analyzeCustomerSegments();

        assertEquals(2, summary.getTotalEvaluatedCustomers());
        assertEquals(new BigDecimal("1100000"), summary.getSegments().get(0).getMonetaryTotal());
        assertEquals("GOLD", summary.getSegments().get(0).getLoyaltyTier());

        verify(orderRepository, times(1)).findByUserIdInAndStatus(anyList(), eq(OrderStatus.COMPLETED));
        verify(loyaltyCardRepository, times(1)).findByUserIdIn(anyList());
        verify(userRepository, never()).findById(anyLong());
        verify(orderRepository, never()).findByUserIdOrderByCreatedAtDesc(anyLong());
        verify(loyaltyCardRepository, never()).findByUserId(anyLong());
    }

    @Test
    void analyzeCustomer_shouldReturnNullWhenUserIdIsNull() {
        assertNull(customerIntelligenceService.analyzeCustomer(null));
        verify(userRepository, never()).findById(any());
    }
}
