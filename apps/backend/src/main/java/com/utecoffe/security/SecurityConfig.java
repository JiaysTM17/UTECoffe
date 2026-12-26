package com.utecoffe.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;


    @Bean
    public org.springframework.security.web.firewall.HttpFirewall httpFirewall() {
        org.springframework.security.web.firewall.StrictHttpFirewall firewall = new org.springframework.security.web.firewall.StrictHttpFirewall();
        firewall.setAllowUrlEncodedSlash(true);
        firewall.setAllowUrlEncodedDoubleSlash(false);
        firewall.setAllowUrlEncodedPercent(true);
        firewall.setAllowBackSlash(false);
        firewall.setAllowUrlEncodedPeriod(false);
        return firewall;
    }

    @Bean
    public PasswordEncoder passwordEncoder(LoginPolicy policy) {
        return new BCryptPasswordEncoder() {
            @Override
            public boolean matches(CharSequence raw, String encoded) {
                return policy.allows(raw) && super.matches(raw, encoded);
            }
        };
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.asList(
            "https://utecoffe.io.vn",
            "https://www.utecoffe.io.vn",
            "http://utecoffe.io.vn",
            "http://www.utecoffe.io.vn",
            "https://*.vercel.app",
            "https://*.onrender.com",
            "http://localhost:*",
            "http://127.0.0.1:*"
        ));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    // 1. REST API Security (Stateless JWT Filter for /api/**)
    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/**")
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/kds/**").hasAnyRole("BARISTA", "STORE_MANAGER", "ADMIN")
                .requestMatchers(
                        "/api/v1/algorithms/rfm-churn",
                        "/api/v1/algorithms/fraud-ring-graph",
                        "/api/v1/algorithms/fraud-risk/**",
                        "/api/v1/algorithms/order-isolation-forest",
                        "/api/v1/algorithms/merkle-audit-proof",
                        "/api/v1/algorithms/operational-anomalies",
                        "/api/v1/algorithms/hmm-customer-states",
                        "/api/v1/algorithms/markov-clv",
                        "/api/v1/algorithms/conformal-revenue-forecast",
                        "/api/v1/algorithms/barista-ewma-quality",
                        "/api/v1/algorithms/kds-sop-alignment",
                        "/api/v1/algorithms/cusum-shrinkage"
                ).hasAnyRole("ADMIN", "STORE_MANAGER")
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/products/**", "/api/categories/**", "/api/stores/**", "/api/inventory/**").hasAnyRole("BARISTA", "STORE_MANAGER", "ADMIN")
                .requestMatchers(org.springframework.http.HttpMethod.PUT, "/api/products/**", "/api/categories/**", "/api/stores/**", "/api/inventory/**").hasAnyRole("BARISTA", "STORE_MANAGER", "ADMIN")
                .requestMatchers(org.springframework.http.HttpMethod.DELETE, "/api/products/**", "/api/categories/**", "/api/stores/**", "/api/inventory/**").hasAnyRole("BARISTA", "STORE_MANAGER", "ADMIN")
                .requestMatchers("/api/products/**", "/api/categories/**", "/api/stores/**", "/api/orders/**", "/api/payments/**", "/api/inventory/**", "/api/reservations/**", "/api/v1/algorithms/**", "/api/reviews/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/barista/**").hasAnyRole("BARISTA", "STORE_MANAGER", "ADMIN")
                .requestMatchers("/api/uploads/**").hasAnyRole("ADMIN", "STORE_MANAGER", "BARISTA", "CUSTOMER")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // 2. Web MVC Security (Session-based Cookie Auth for Storefront, Admin & Barista KDS)
    @Bean
    @Order(2)
    public SecurityFilterChain webSecurityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.ignoringRequestMatchers("/ws-utecoffe/**", "/h2-console/**", "/auth/login-process"))
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
            .authorizeHttpRequests(auth -> auth
                // Static resources
                .requestMatchers("/actuator/health/**", "/actuator/health", "/actuator/info").permitAll()
                .requestMatchers("/h2-console/**").permitAll()
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                .requestMatchers("/static/**", "/assets/**", "/css/**", "/js/**", "/images/**", "/favicon.ico", "/robots.txt", "/sitemap.xml", "/access-denied").permitAll()
                // Public storefront pages
                .requestMatchers("/", "/ping", "/menu/**", "/stores/**", "/story/**", "/reservation/**", "/cart/**", "/checkout/**", "/orders/tracking/**").permitAll()
                .requestMatchers("/diag", "/threads", "/sync-catalog").hasRole("ADMIN")
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers("/ws-utecoffe/**").permitAll()
                // Role-restricted areas
                .requestMatchers("/admin/**").hasAnyRole("ADMIN", "STORE_MANAGER")
                .requestMatchers("/barista/**").hasAnyRole("BARISTA", "STORE_MANAGER", "ADMIN")
                .requestMatchers("/profile/**", "/orders/my-orders/**").authenticated()
                .anyRequest().permitAll()
            )
            .formLogin(form -> form
                .loginPage("/auth/login")
                .loginProcessingUrl("/auth/login-process")
                .defaultSuccessUrl("/", false)
                .failureUrl("/auth/login?error=true")
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    if (accessDeniedException instanceof org.springframework.security.web.csrf.CsrfException) {
                        response.sendError(jakarta.servlet.http.HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token");
                        return;
                    }
                    String accept = request.getHeader("Accept");
                    String xrw = request.getHeader("X-Requested-With");
                    if (!"GET".equalsIgnoreCase(request.getMethod())
                            || "XMLHttpRequest".equalsIgnoreCase(xrw)
                            || (accept != null && accept.contains("application/json"))) {
                        response.setStatus(jakarta.servlet.http.HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json;charset=UTF-8");
                        response.getWriter().write("{\"success\":false,\"message\":\"Bạn không có quyền truy cập vào phân hệ này (403).\"}");
                        return;
                    }
                    response.sendRedirect(request.getContextPath() + "/access-denied");
                })
            )
            .logout(logout -> logout
                .logoutUrl("/auth/logout")
                .logoutSuccessUrl("/auth/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("UTECOFFE_SESSION", "JSESSIONID")
                .permitAll()
            );

        return http.build();
    }
}
