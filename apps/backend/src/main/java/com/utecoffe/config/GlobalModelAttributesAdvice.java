package com.utecoffe.config;

import com.utecoffe.entity.LoyaltyCard;
import com.utecoffe.entity.Store;
import com.utecoffe.entity.User;
import com.utecoffe.repository.LoyaltyCardRepository;
import com.utecoffe.repository.StoreRepository;
import com.utecoffe.repository.UserRepository;
import com.utecoffe.service.StoreService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice(basePackages = "com.utecoffe.controller.mvc")
public class GlobalModelAttributesAdvice {

    private static final String REQ_ATTR_USER = "__UTE_CURRENT_USER__";
    private static final String REQ_ATTR_USER_RESOLVED = "__UTE_CURRENT_USER_RESOLVED__";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LoyaltyCardRepository loyaltyCardRepository;

    @Autowired(required = false)
    private StoreService storeService;

    @Autowired(required = false)
    private StoreRepository storeRepository;

    @org.springframework.beans.factory.annotation.Value("${springdoc.swagger-ui.enabled:false}")
    private boolean swaggerUiEnabled;

    @ModelAttribute("swaggerUiEnabled")
    public boolean isSwaggerUiEnabled() {
        return swaggerUiEnabled;
    }

    @ModelAttribute("activeStoreCount")
    public int getActiveStoreCount() {
        if (storeService != null) {
            List<Store> active = storeService.getAllActiveStores();
            return active != null ? active.size() : 0;
        }
        return storeRepository != null ? storeRepository.findByIsActiveTrue().size() : 0;
    }

    @ModelAttribute("totalStoreCount")
    public long getTotalStoreCount() {
        if (storeRepository != null) {
            return storeRepository.count();
        }
        return getActiveStoreCount();
    }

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
