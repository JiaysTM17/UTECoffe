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
        if (storeId == null || storeId <= 0) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Mã chi nhánh không hợp lệ"));
        }
        int safeGuestCount = Math.max(1, Math.min(50, guestCount));
        Long userId = null;
        if (userDetails != null) {
            User user = authService.getByEmail(userDetails.getUsername());
            if (user != null) userId = user.getId();
        }
        java.time.LocalDateTime parsed = null;
        if (desiredTime != null && !desiredTime.isBlank()) {
            try {
                parsed = java.time.LocalDateTime.parse(desiredTime.trim());
            } catch (java.time.format.DateTimeParseException ex) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Định dạng thời gian desiredTime không hợp lệ (ISO-8601)"));
            }
        }
        return ResponseEntity.ok(ApiResponse.success(
                reservationYieldService.optimizeReservationSlots(storeId, safeGuestCount, parsed, userId),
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
        if (id == null || id <= 0) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Mã đặt bàn không hợp lệ"));
        }
        TableReservation res = reservationService.getReservationById(id);
        if (res.getUser() != null && !isStaffPrincipal(userDetails)) {
            if (userDetails == null) {
                return ResponseEntity.status(401).body(ApiResponse.error("Vui lòng đăng nhập để xem lịch đặt bàn"));
            }
            User caller = authService.getByEmail(userDetails.getUsername());
            if (caller == null || !res.getUser().getId().equals(caller.getId())) {
                return ResponseEntity.status(403).body(ApiResponse.error("Bạn không có quyền xem lịch đặt bàn của người dùng khác"));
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
            String rawReason = (body != null && body.get("reason") != null)
                    ? body.get("reason").trim()
                    : "Khách hàng yêu cầu hủy đặt bàn";
            String safeReason = rawReason.length() > 500 ? rawReason.substring(0, 500) : rawReason;
            TableReservation res = reservationService.cancelReservation(id, userId, safeReason);
            return ResponseEntity.ok(ApiResponse.success(res, "Hủy lịch đặt bàn thành công"));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        }
    }

    @GetMapping("/store/{storeId}")
    public ResponseEntity<ApiResponse<java.util.List<TableReservation>>> getStoreReservations(
            @PathVariable Long storeId,
            @AuthenticationPrincipal UserDetails userDetails) {
        if (storeId == null || storeId <= 0) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Mã chi nhánh không hợp lệ"));
        }
        java.util.List<TableReservation> list = reservationService.getStoreReservations(storeId);
        if (!isStaffPrincipal(userDetails) && list != null) {
            java.util.List<TableReservation> maskedList = new java.util.ArrayList<>(list.size());
            for (TableReservation r : list) {
                if (r != null) {
                    // Build detached copy so JPA persistence context never flushes nulled note/user
                    maskedList.add(TableReservation.builder()
                            .id(r.getId())
                            .user(null)
                            .store(r.getStore())
                            .storeTable(r.getStoreTable())
                            .reservationTime(r.getReservationTime())
                            .guestCount(r.getGuestCount())
                            .status(r.getStatus())
                            .note(null)
                            .createdAt(r.getCreatedAt())
                            .build());
                }
            }
            return ResponseEntity.ok(ApiResponse.success(maskedList, "Danh sách đặt bàn tại chi nhánh"));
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
