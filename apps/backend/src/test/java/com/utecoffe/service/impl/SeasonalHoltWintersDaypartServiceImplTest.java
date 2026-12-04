package com.utecoffe.service.impl;

import com.utecoffe.dto.response.HoltWintersIntradayDto;
import com.utecoffe.enums.OrderStatus;
import com.utecoffe.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeasonalHoltWintersDaypartServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private SeasonalHoltWintersDaypartServiceImpl service;

    @Test
    void forecastIntradayDayparts_shouldUseCountQueryInsteadOfFindAll() {
        when(orderRepository.countByStoreIdAndStatusNot(2L, OrderStatus.CANCELLED)).thenReturn(15L);

        HoltWintersIntradayDto dto = service.forecastIntradayDayparts(2L);

        assertEquals(2L, dto.getStoreId());
        assertEquals(5, dto.getDaypartForecasts().size());
        assertTrue(dto.getNextDayTotalProjectedCups() > 0);
        verify(orderRepository, times(1)).countByStoreIdAndStatusNot(2L, OrderStatus.CANCELLED);
        verify(orderRepository, never()).findAll();
    }

    @Test
    void fitMultiplicativeHoltWinters_shouldSanitizeNanSeriesAndInvalidSmoothingParams() {
        double[] dirtySeries = {Double.NaN, 10.0, 20.0, Double.POSITIVE_INFINITY, 15.0, 12.0, 14.0, 22.0, 18.0, 16.0};
        var res = SeasonalHoltWintersDaypartServiceImpl.fitMultiplicativeHoltWinters(
                dirtySeries, 5, Double.NaN, -0.5, 2.5);

        assertEquals(5, res.nextCycleForecasts().length);
        for (double f : res.nextCycleForecasts()) {
            assertTrue(Double.isFinite(f) && f >= 1.0);
        }
    }
}
