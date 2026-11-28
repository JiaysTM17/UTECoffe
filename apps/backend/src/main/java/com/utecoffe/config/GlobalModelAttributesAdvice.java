package com.utecoffe.config;

import com.utecoffe.entity.LoyaltyCard;
import com.utecoffe.entity.User;
import com.utecoffe.repository.LoyaltyCardRepository;
import com.utecoffe.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(basePackages = "com.utecoffe.controller.mvc")
public class GlobalModelAttributesAdvice {

    private static final String REQ_ATTR_USER = "__UTE_CURRENT_USER__";
    private static final String REQ_ATTR_USER_RESOLVED = "__UTE_CURRENT_USER_RESOLVED__";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LoyaltyCardRepository loyaltyCardRepository;

    @ModelAttribute("currentUser")
    public User getCurrentUser(HttpServletRequest request) {
        if (request != null && Boolean.TRUE.equals(request.getAttribute(REQ_ATTR_USER_RESOLVED))) {
            return (User) request.getAttribute(REQ_ATTR_USER);
        }
        User resolved = null;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            String email = auth.getName();
            if (email != null) {
                resolved = userRepository.findByEmail(email.trim().toLowerCase())
                        .or(() -> userRepository.findByEmail(email.trim()))
                        .orElse(null);
            }
        }
        if (request != null) {
            request.setAttribute(REQ_ATTR_USER_RESOLVED, Boolean.TRUE);
            request.setAttribute(REQ_ATTR_USER, resolved);
        }
        return resolved;
    }

    @ModelAttribute("currentLoyaltyCard")
    public LoyaltyCard getCurrentLoyaltyCard(HttpServletRequest request) {
        User user = getCurrentUser(request);
        if (user != null && user.getId() != null) {
            return loyaltyCardRepository.findByUserId(user.getId()).orElse(null);
        }
        return null;
    }
}
