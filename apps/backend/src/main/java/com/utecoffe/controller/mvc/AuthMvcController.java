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
}
