package com.utecoffe.controller.api;

import com.utecoffe.dto.response.ReservationYieldPlanDto;
import com.utecoffe.entity.TableReservation;
import com.utecoffe.entity.User;
import com.utecoffe.service.AuthService;
import com.utecoffe.service.ReservationYieldService;
import com.utecoffe.service.TableReservationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationRestControllerTest {

    @Mock
    private TableReservationService reservationService;
    @Mock
    private AuthService authService;
    @Mock
    private ReservationYieldService reservationYieldService;

    @InjectMocks
    private ReservationRestController controller;

    @Test
    void getReservation_shouldReturn401ForAnonymousCallerOnOwnedReservation() {
        User owner = User.builder().id(10L).email("owner@utecoffe.vn").build();
        TableReservation owned = TableReservation.builder().id(5L).user(owner).build();
        when(reservationService.getReservationById(5L)).thenReturn(owned);

        var resp = controller.getReservation(5L, null);
        assertEquals(401, resp.getStatusCode().value());
    }

    @Test
    void getStoreReservations_shouldMaskUserAndNoteForNonStaff() {
        User owner = User.builder().id(10L).email("owner@utecoffe.vn").build();
        TableReservation res = TableReservation.builder()
                .id(7L)
                .user(owner)
                .note("VIP corner 0901234789")
                .build();
        when(reservationService.getStoreReservations(1L)).thenReturn(List.of(res));

        UserDetails customer = org.springframework.security.core.userdetails.User
                .withUsername("guest@utecoffe.vn").password("x").authorities("ROLE_CUSTOMER").build();

        var resp = controller.getStoreReservations(1L, customer);
        assertEquals(200, resp.getStatusCode().value());
        TableReservation masked = resp.getBody().getData().get(0);
        assertNull(masked.getNote());
        assertNull(masked.getUser());
    }

    @Test
    void getSmartSlots_shouldClampGuestCountAndRejectInvalidDesiredTime() {
        var badResp = controller.getSmartSlots(1L, 4, "not-a-timestamp", null);
        assertEquals(400, badResp.getStatusCode().value());

        when(reservationYieldService.optimizeReservationSlots(eq(1L), eq(50), isNull(), isNull()))
                .thenReturn(new ReservationYieldPlanDto());
        var okResp = controller.getSmartSlots(1L, 999, null, null);
        assertEquals(200, okResp.getStatusCode().value());
        verify(reservationYieldService).optimizeReservationSlots(1L, 50, null, null);
    }
}
