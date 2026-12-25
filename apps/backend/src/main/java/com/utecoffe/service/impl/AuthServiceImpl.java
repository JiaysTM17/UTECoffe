package com.utecoffe.service.impl;

import com.utecoffe.dto.request.LoginRequest;
import com.utecoffe.dto.request.RegisterRequest;
import com.utecoffe.dto.response.JwtAuthResponse;
import com.utecoffe.entity.LoyaltyCard;
import com.utecoffe.entity.Role;
import com.utecoffe.entity.User;
import com.utecoffe.enums.LoyaltyTier;
import com.utecoffe.enums.RoleName;
import com.utecoffe.repository.LoyaltyCardRepository;
import com.utecoffe.repository.RoleRepository;
import com.utecoffe.repository.UserRepository;
import com.utecoffe.security.JwtTokenProvider;
import com.utecoffe.security.LoginPolicy;
import com.utecoffe.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private LoyaltyCardRepository loyaltyCardRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Override
    public JwtAuthResponse authenticateApi(LoginRequest request) {
        if (request == null || request.getEmailOrPhone() == null || request.getEmailOrPhone().isBlank()
                || request.getPassword() == null || request.getPassword().isBlank()) {
            throw new IllegalArgumentException("Email/so dien thoai va mat khau khong duoc de trong");
        }
        String rawIdentifier = request.getEmailOrPhone().trim();
        String normalized = rawIdentifier.contains("@") ? rawIdentifier.toLowerCase(Locale.ROOT) : rawIdentifier;

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalized, request.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String token = tokenProvider.generateToken(authentication);

        String authPrincipalName = authentication.getName();
        User user = userRepository.findByEmailOrPhoneNumber(normalized, normalized)
                .or(() -> normalized.equals(rawIdentifier) ? Optional.empty() : userRepository.findByEmailOrPhoneNumber(rawIdentifier, rawIdentifier))
                .or(() -> (authPrincipalName == null || authPrincipalName.isBlank()) ? Optional.empty() : userRepository.findByEmail(authPrincipalName))
                .orElseThrow(() -> new java.util.NoSuchElementException("Không tìm thấy tài khoản người dùng"));

        String roleName = (user.getRole() != null && user.getRole().getName() != null)
                ? user.getRole().getName().name()
                : RoleName.ROLE_CUSTOMER.name();

        return JwtAuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(roleName)
                .build();
    }

    @Override
    @Transactional
    public User register(RegisterRequest request) {
        if (request == null || request.getEmail() == null || request.getEmail().isBlank()) {
            throw new IllegalArgumentException("Email khong duoc de trong");
        }
        if (request.getPhoneNumber() == null || request.getPhoneNumber().isBlank()) {
            throw new IllegalArgumentException("So dien thoai khong duoc de trong");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6
                || LoginPolicy.DEMO_PASSWORD.equals(request.getPassword())) {
            throw new IllegalArgumentException("Hãy chọn mật khẩu khác có ít nhất 6 ký tự");
        }
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String normalizedPhone = request.getPhoneNumber().trim();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email da ton tai trong he thong: " + normalizedEmail);
        }
        if (userRepository.existsByPhoneNumber(normalizedPhone)) {
            throw new IllegalArgumentException("So dien thoai da ton tai: " + normalizedPhone);
        }

        Role customerRole = roleRepository.findByName(RoleName.ROLE_CUSTOMER)
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .name(RoleName.ROLE_CUSTOMER)
                        .description("Khach hang tieu chuan")
                        .build()));

        String rawFullName = request.getFullName() != null ? request.getFullName().trim() : "";
        String safeFullName = rawFullName.isEmpty() ? "Thành Viên UTE" : rawFullName;

        User user = User.builder()
                .fullName(safeFullName)
                .email(normalizedEmail)
                .phoneNumber(normalizedPhone)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(customerRole)
                .status(true)
                .build();

        User savedUser;
        try {
            savedUser = userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException("Email hoac so dien thoai da ton tai trong he thong");
        }

        // Auto-create UTEClub Loyalty Card
        LoyaltyCard loyaltyCard = LoyaltyCard.builder()
                .user(savedUser)
                .cardNumber("UTE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .pointsBalance(0)
                .lifetimePoints(0)
                .tier(LoyaltyTier.BRONZE)
                .build();
        loyaltyCardRepository.save(loyaltyCard);

        return savedUser;
    }

    @Override
    public User getByEmail(String email) {
        if (email == null || email.isBlank()) return null;
        String trimmed = email.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        return userRepository.findByEmail(lower)
                .or(() -> lower.equals(trimmed) ? Optional.empty() : userRepository.findByEmail(trimmed))
                .orElse(null);
    }
}
