package com.utecoffe.service.impl;

import com.utecoffe.dto.request.LoginRequest;
import com.utecoffe.dto.request.RegisterRequest;
import com.utecoffe.dto.response.JwtAuthResponse;
import com.utecoffe.entity.Role;
import com.utecoffe.entity.User;
import com.utecoffe.enums.RoleName;
import com.utecoffe.repository.LoyaltyCardRepository;
import com.utecoffe.repository.RoleRepository;
import com.utecoffe.repository.UserRepository;
import com.utecoffe.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private LoyaltyCardRepository loyaltyCardRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider tokenProvider;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void register_shouldRejectShortPassword() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("user@utecoffe.vn");
        req.setPhoneNumber("0901234567");
        req.setPassword("123");

        assertThrows(IllegalArgumentException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_shouldConvertConcurrentDataIntegrityViolationToIllegalArgument() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("User@UTECoffe.vn");
        req.setPhoneNumber("0901234567");
        req.setPassword("secret123");
        req.setFullName("   ");

        Role role = Role.builder().id(1L).name(RoleName.ROLE_CUSTOMER).build();
        when(userRepository.existsByEmail("user@utecoffe.vn")).thenReturn(false);
        when(userRepository.existsByPhoneNumber("0901234567")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_CUSTOMER)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThrows(IllegalArgumentException.class, () -> authService.register(req));
    }

    @Test
    void authenticateApi_shouldRejectBlankCredentialsBeforeAuthManager() {
        LoginRequest req = new LoginRequest();
        req.setEmailOrPhone("   ");
        req.setPassword("secret");

        assertThrows(IllegalArgumentException.class, () -> authService.authenticateApi(req));
        verify(authenticationManager, never()).authenticate(any());
    }

    @Test
    void authenticateApi_shouldFallbackToPrincipalEmailAndDefaultRole() {
        LoginRequest req = new LoginRequest();
        req.setEmailOrPhone("Admin@UTECoffe.vn");
        req.setPassword("secret123");

        Authentication auth = new UsernamePasswordAuthenticationToken("Admin@UTECoffe.vn", null);
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(tokenProvider.generateToken(auth)).thenReturn("jwt-token");
        when(userRepository.findByEmailOrPhoneNumber("admin@utecoffe.vn", "admin@utecoffe.vn"))
                .thenReturn(Optional.empty());
        User legacyUser = User.builder()
                .id(7L)
                .fullName("Legacy Admin")
                .email("Admin@UTECoffe.vn")
                .role(null)
                .build();
        when(userRepository.findByEmailOrPhoneNumber("Admin@UTECoffe.vn", "Admin@UTECoffe.vn"))
                .thenReturn(Optional.of(legacyUser));

        JwtAuthResponse res = authService.authenticateApi(req);

        assertEquals("jwt-token", res.getAccessToken());
        assertEquals(7L, res.getUserId());
        assertEquals("ROLE_CUSTOMER", res.getRole());
    }
}
