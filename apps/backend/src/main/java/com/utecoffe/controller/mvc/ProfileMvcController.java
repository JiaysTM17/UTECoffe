package com.utecoffe.controller.mvc;

import com.utecoffe.entity.LoyaltyCard;
import com.utecoffe.entity.User;
import com.utecoffe.repository.LoyaltyCardRepository;
import com.utecoffe.repository.LoyaltyTransactionRepository;
import com.utecoffe.repository.UserCouponRepository;
import com.utecoffe.service.AuthService;
import com.utecoffe.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ProfileMvcController {

    @Autowired
    private AuthService authService;

    @Autowired
    private com.utecoffe.repository.UserRepository userRepository;

    @Autowired
    private com.utecoffe.service.LoyaltyService loyaltyService;

    @Autowired
    private LoyaltyCardRepository loyaltyCardRepository;

    @Autowired
    private LoyaltyTransactionRepository loyaltyTransactionRepository;

    @Autowired
    private UserCouponRepository userCouponRepository;

    @Autowired
    private OrderService orderService;

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/auth/login";
        }
        User user = authService.getByEmail(userDetails.getUsername());
        if (user == null) {
            return "redirect:/auth/login";
        }

        LoyaltyCard card = loyaltyService.getOrCreateCardForUser(user.getId());

        java.util.List<com.utecoffe.entity.Order> userOrders = orderService.getUserOrders(user.getId());
        boolean isNewUser = userOrders == null || userOrders.stream()
                .noneMatch(o -> o != null && o.getStatus() != com.utecoffe.enums.OrderStatus.CANCELLED
                        && o.getSubtotal() != null && o.getSubtotal().signum() > 0);
        var coupons = userCouponRepository.findByUserIdAndIsUsedFalse(user.getId()).stream()
                .filter(uc -> uc != null && uc.getCoupon() != null
                        && (isNewUser || !"UTE2026".equalsIgnoreCase(uc.getCoupon().getCode())))
                .toList();

        model.addAttribute("user", user);
        model.addAttribute("loyaltyCard", card);
        if (card != null) {
            model.addAttribute("pointsHistory", loyaltyTransactionRepository.findByLoyaltyCardIdOrderByCreatedAtDesc(card.getId()));
        }
        model.addAttribute("userCoupons", coupons);
        model.addAttribute("orders", userOrders);
        return "customer/profile";
    }

    @GetMapping("/profile/update")
    public String redirectProfileUpdate() {
        return "redirect:/profile";
    }

    @org.springframework.web.bind.annotation.PostMapping("/profile/update")
    public String updateProfile(
            @org.springframework.web.bind.annotation.RequestParam(name = "fullName", required = false) String fullName,
            @org.springframework.web.bind.annotation.RequestParam(name = "phoneNumber", required = false) String phoneNumber,
            @AuthenticationPrincipal UserDetails userDetails,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        if (userDetails == null) {
            return "redirect:/auth/login";
        }
        User user = authService.getByEmail(userDetails.getUsername());
        if (user == null) {
            return "redirect:/auth/login";
        }
        if (fullName != null && !fullName.isBlank()) {
            String safeName = fullName.trim();
            user.setFullName(safeName.length() > 120 ? safeName.substring(0, 120) : safeName);
        }
        if (phoneNumber != null && !phoneNumber.isBlank()) {
            String trimmedPhone = phoneNumber.trim();
            String digitsOnly = trimmedPhone.replaceAll("[\\s\\-\\.\\+()]", "");
            if (!digitsOnly.matches("^\\d{8,15}$")) {
                redirectAttributes.addFlashAttribute("errorMessage", "Số điện thoại không hợp lệ (cần 8-15 chữ số)!");
                return "redirect:/profile?error=invalid_phone";
            }
            var existingOwner = userRepository.findByEmailOrPhoneNumber(trimmedPhone, trimmedPhone).orElse(null);
            if (existingOwner != null && !existingOwner.getId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Số điện thoại này đã được liên kết với một tài khoản khác!");
                return "redirect:/profile?error=duplicate_phone";
            }
            user.setPhoneNumber(trimmedPhone);
        }
        userRepository.save(user);
        redirectAttributes.addFlashAttribute("successMessage", "Cập nhật hồ sơ thành viên thành công!");
        return "redirect:/profile?updated=true";
    }
}
