package com.utecoffe.security;

import com.utecoffe.entity.User;
import com.utecoffe.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String emailOrPhone) throws UsernameNotFoundException {
        String raw = emailOrPhone != null ? emailOrPhone.trim() : "";
        String normalized = raw.contains("@") ? raw.toLowerCase(java.util.Locale.ROOT) : raw;
        User user = userRepository.findByEmailOrPhoneNumber(normalized, normalized)
                .or(() -> normalized.equals(raw) ? java.util.Optional.empty() : userRepository.findByEmailOrPhoneNumber(raw, raw))
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email or phone: " + raw));

        if (!Boolean.TRUE.equals(user.getStatus())) {
            throw new UsernameNotFoundException("Account is inactive or disabled: " + raw);
        }

        String roleAuthority = (user.getRole() != null && user.getRole().getName() != null)
                ? user.getRole().getName().name()
                : "ROLE_CUSTOMER";
        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPasswordHash(),
                Collections.singletonList(new SimpleGrantedAuthority(roleAuthority))
        );
    }
}
