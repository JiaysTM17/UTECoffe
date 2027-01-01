package com.utecoffe.controller.mvc;

import com.utecoffe.dto.request.RegisterRequest;
import com.utecoffe.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Locale;
import java.util.Map;

import com.utecoffe.service.PasswordResetService;
import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/auth")
public class AuthMvcController {

    private static final Map<String, String> QUICK_TRIAL_ACCOUNTS = Map.of(
            "bronze", "phuong.bronze@utecoffe.vn",
            "silver", "bao.silver@utecoffe.vn",
            "diamond", "vy.diamond@utecoffe.vn",
            "barista", "barista.thuduc@utecoffe.vn",
            "admin", "admin@utecoffe.vn"
    );

    @Autowired(required = false)
    private AuthService authService;

    @Autowired(required = false)
    private UserDetailsService userDetailsService;
    
    @Autowired
    private PasswordResetService passwordResetService;

    @Value("${app.quick-login.enabled:true}")
    private boolean quickLoginEnabled = true;

    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("quickLoginEnabled", quickLoginEnabled);
        return "customer/login";
    }

    @PostMapping("/quick-login")
    public String quickLogin(
            @RequestParam(value = "account", required = false) String account,
            HttpServletRequest request,
            HttpServletResponse response) {
        String key = account != null ? account.trim().toLowerCase(Locale.ROOT) : "";
        String targetEmail = QUICK_TRIAL_ACCOUNTS.get(key);
        if (!quickLoginEnabled || targetEmail == null || userDetailsService == null) {
            return "redirect:/auth/login?error=true";
        }
        try {
            UserDetails userDetails = userDetailsService.loadUserByUsername(targetEmail);
            HttpSession existing = request.getSession(false);
            if (existing != null) {
                request.changeSessionId();
            } else {
                request.getSession(true);
            }
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities());
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);

            if ("admin".equals(key)) {
                return "redirect:/admin/dashboard";
            }
            if ("barista".equals(key)) {
                return "redirect:/barista/kds";
            }
            return "redirect:/";
        } catch (UsernameNotFoundException ex) {
            return "redirect:/auth/login?error=true";
        }
    }

    @GetMapping("/register")
    public String register(Model model) {
        if (!model.containsAttribute("registerForm")) {
            model.addAttribute("registerForm", new RegisterRequest());
        }
        return "customer/register";
    }

    @PostMapping("/register")
    public String processRegister(
            @Valid @ModelAttribute("registerForm") RegisterRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            String firstErr = bindingResult.getAllErrors().get(0).getDefaultMessage();
            model.addAttribute("errorMessage", firstErr != null ? firstErr : "Thông tin đăng ký chưa hợp lệ.");
            return "customer/register";
        }
        try {
            if (authService != null) {
                authService.register(request);
            }
            redirectAttributes.addAttribute("registered", "true");
            return "redirect:/auth/login";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "customer/register";
        }
    }
    

    private static final String RESET_EMAIL_SESSION = "passwordResetEmail";
    private static final String RESET_OTP_ID_SESSION = "passwordResetOtpId";

    @GetMapping("/forgot-password")
    public String forgotPassword() {
        return "customer/forgot-password";
    }

    @PostMapping("/send-otp")
    public String sendOtp(
            @RequestParam("email") String email,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (email == null || email.isBlank()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Vui lòng nhập địa chỉ email."
            );
            return "redirect:/auth/forgot-password";
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (normalizedEmail.length() > 254
                || !normalizedEmail.matches(
                        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Địa chỉ email không hợp lệ."
            );
            return "redirect:/auth/forgot-password";
        }

        try {
            passwordResetService.sendOtp(normalizedEmail);

            session.removeAttribute(RESET_OTP_ID_SESSION);
            session.setAttribute(RESET_EMAIL_SESSION, normalizedEmail);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Nếu email tồn tại trong hệ thống, mã OTP sẽ được gửi đến hộp thư của bạn."
            );

            return "redirect:/auth/verify-otp";

        } catch (IllegalStateException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Không thể gửi mã OTP lúc này. Vui lòng thử lại sau."
            );

            return "redirect:/auth/forgot-password";
        }
    }

    @GetMapping("/verify-otp")
    public String verifyOtpPage(HttpSession session) {

        if (session.getAttribute(RESET_EMAIL_SESSION) == null) {
            return "redirect:/auth/forgot-password";
        }

        return "customer/verify-otp";
    }

    @PostMapping("/verify-otp")
    public String verifyOtp(
            @RequestParam("otp") String otp,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        String email = (String) session.getAttribute(RESET_EMAIL_SESSION);

        if (email == null) {
            return "redirect:/auth/forgot-password";
        }

        if (otp == null || !otp.matches("\\d{6}")) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Vui lòng nhập mã OTP gồm 6 chữ số."
            );
            return "redirect:/auth/verify-otp";
        }

        try {
            Long otpId = passwordResetService.verifyOtp(email, otp);

            session.setAttribute(RESET_OTP_ID_SESSION, otpId);

            return "redirect:/auth/reset-password";

        } catch (IllegalArgumentException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage", ex.getMessage()
            );

            return "redirect:/auth/verify-otp";
        }
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(HttpSession session) {

        if (session.getAttribute(RESET_OTP_ID_SESSION) == null) {
            return "redirect:/auth/forgot-password";
        }

        return "customer/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Long otpId = (Long) session.getAttribute(RESET_OTP_ID_SESSION);

        if (otpId == null) {
            return "redirect:/auth/forgot-password";
        }

        if (newPassword == null || newPassword.length() < 6) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Mật khẩu phải có ít nhất 6 ký tự."
            );
            return "redirect:/auth/reset-password";
        }

        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Mật khẩu xác nhận không khớp."
            );
            return "redirect:/auth/reset-password";
        }

        try {
            passwordResetService.resetPassword(otpId, newPassword);

            session.removeAttribute(RESET_OTP_ID_SESSION);
            session.removeAttribute(RESET_EMAIL_SESSION);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đặt lại mật khẩu thành công. Vui lòng đăng nhập lại."
            );

            return "redirect:/auth/login";

        } catch (IllegalArgumentException ex) {

            session.removeAttribute(RESET_OTP_ID_SESSION);
            session.removeAttribute(RESET_EMAIL_SESSION);

            redirectAttributes.addFlashAttribute(
                    "errorMessage", ex.getMessage()
            );

            return "redirect:/auth/forgot-password";
        }
    }
}
