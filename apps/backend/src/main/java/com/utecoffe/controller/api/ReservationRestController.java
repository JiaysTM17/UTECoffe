package com.utecoffe.controller.api;

import com.utecoffe.dto.request.ReservationRequest;
import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.entity.TableReservation;
import com.utecoffe.entity.User;
import com.utecoffe.service.AuthService;
import com.utecoffe.service.TableReservationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reservations")
public class ReservationRestController {

    @Autowired
    private TableReservationService reservationService;

    @Autowired
    private AuthService authService;

    @Autowired
    private com.utecoffe.service.ReservationYieldService reservationYieldService;

    @Autowired
    private com.utecoffe.service.SeatingBidPriceRevenueService seatingBidPriceRevenueService;

    @GetMapping("/bid-price/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.TableBidPriceControlDto>> getBidPriceGating(
            @PathVariable Long storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                seatingBidPriceRevenueService.computeBidPriceGating(storeId),
                "Ngưỡng giá bóng Bid-Price DP và điều tiết giữ bàn giờ cao điểm"));
    }

    @GetMapping("/smart-slots/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.ReservationYieldPlanDto>> getSmartSlots(
            @PathVariable Long storeId,
            @RequestParam(value = "guestCount", defaultValue = "2") int guestCount,
            @RequestParam(value = "desiredTime", required = false) String desiredTime,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = null;
        if (userDetails != null) {
            User user = authService.getByEmail(userDetails.getUsername());
            if (user != null) userId = user.getId();
        }
        java.time.LocalDateTime parsed = null;
        if (desiredTime != null && !desiredTime.isBlank()) {
            try { parsed = java.time.LocalDateTime.parse(desiredTime); } catch (Exception ignored) {}
        }
        return ResponseEntity.ok(ApiResponse.success(
                reservationYieldService.optimizeReservationSlots(storeId, guestCount, parsed, userId),
                "Đề xuất khung giờ bàn trống tối ưu theo đồ thị khoảng"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TableReservation>> createReservation(
            @Valid @RequestBody ReservationRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = null;
        if (userDetails != null) {
            User user = authService.getByEmail(userDetails.getUsername());
            if (user != null) userId = user.getId();
        }
        TableReservation res = reservationService.createReservation(request, userId);
        return ResponseEntity.ok(ApiResponse.success(res, "Đặt bàn thành công! UTECoffe hân hạnh được đón tiếp bạn thưởng thức không gian cà phê đặc sản."));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TableReservation>> getReservation(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        TableReservation res = reservationService.getReservationById(id);
        if (res.getUser() != null && !isStaffPrincipal(userDetails)) {
            User caller = (userDetails != null) ? authService.getByEmail(userDetails.getUsername()) : null;
            if (userDetails != null && (caller == null || !res.getUser().getId().equals(caller.getId()))) {
                return ResponseEntity.status(403).body(ApiResponse.error("Bạn không có quyền xem lịch đặt bàn của người dùng khác"));
            }
            if (userDetails == null) {
                res.setNote("Đã ẩn ghi chú bảo mật");
            }
        }
        return ResponseEntity.ok(ApiResponse.success(res, "Chi tiết thông tin đặt bàn"));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<TableReservation>> cancelReservation(
            @PathVariable Long id,
            @RequestBody(required = false) java.util.Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            Long userId = null;
            if (userDetails != null) {
                User user = authService.getByEmail(userDetails.getUsername());
                if (user != null) userId = user.getId();
            }
            String reason = (body != null) ? body.get("reason") : "Khách hàng yêu cầu hủy đặt bàn";
            TableReservation res = reservationService.cancelReservation(id, userId, reason);
            return ResponseEntity.ok(ApiResponse.success(res, "Hủy lịch đặt bàn thành công"));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @GetMapping("/store/{storeId}")
    public ResponseEntity<ApiResponse<java.util.List<TableReservation>>> getStoreReservations(
            @PathVariable Long storeId,
            @AuthenticationPrincipal UserDetails userDetails) {
        java.util.List<TableReservation> list = reservationService.getStoreReservations(storeId);
        if (!isStaffPrincipal(userDetails) && list != null) {
            for (TableReservation r : list) {
                if (r != null) {
                    r.setNote(null);
                }
            }
        }
        return ResponseEntity.ok(ApiResponse.success(list, "Danh sách đặt bàn tại chi nhánh"));
    }

    private static boolean isStaffPrincipal(UserDetails userDetails) {
        return userDetails != null && userDetails.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())
                        || "ROLE_STORE_MANAGER".equals(a.getAuthority())
                        || "ROLE_BARISTA".equals(a.getAuthority()));
    }

    @GetMapping("/utilization/{storeId}")
    public ResponseEntity<ApiResponse<com.utecoffe.dto.response.TableUtilizationDto>> getTableUtilization(@PathVariable Long storeId) {
        com.utecoffe.dto.response.TableUtilizationDto dto = reservationService.getTableUtilization(storeId);
        return ResponseEntity.ok(ApiResponse.success(dto, "Báo cáo công suất và hiện trạng bàn chi nhánh"));
    }
}
