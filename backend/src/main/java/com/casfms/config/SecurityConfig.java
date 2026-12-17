package com.casfms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Güvenlik ayarları: oturum (session) tabanlı giriş, 3 rol, CSRF açık (REQ-AUTH-01..04).
 *
 * - /login React'in sayfasıdır: Spring'in form login'i ve httpBasic kapalı; giriş POST /api/auth/login ile yapılır.
 * - Statik dosyalar ve SPA yolları herkese açık; veri yalnızca /api üzerinden gelir.
 * - Oturumsuz /api isteği → 401 JSON, yetkisiz rol → 403 JSON.
 * - CSRF: SPA yaklaşımı (XSRF-TOKEN çerezi → X-XSRF-TOKEN başlığı). /api/auth/login muaf.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper objectMapper) throws Exception {
        JsonSecurityErrorHandler errorHandler = new JsonSecurityErrorHandler(objectMapper);

        http
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable) // çıkış AuthController'da: POST /api/auth/logout
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
                .ignoringRequestMatchers("/api/auth/login"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/login", "/api/health").permitAll()
                // Dış hava durumu servisi simülasyonu (REQ-WX-01): gerçek dış servis gibi oturumsuz erişilir
                .requestMatchers("/api/mock-weather").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/planner/**").hasRole("PLANNER")
                .requestMatchers("/api/pilot/**").hasRole("PILOT")
                .requestMatchers("/api/**").authenticated()
                // Statik dosyalar (/, /index.html, /assets/**, favicon) ve SPA yolları (/login, /admin ...)
                .anyRequest().permitAll())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(errorHandler)
                .accessDeniedHandler(errorHandler));
        return http.build();
    }

    /** Parolalar BCrypt ile hash'lenir (REQ-AUTH-04). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
