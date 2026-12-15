package com.casfms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

/**
 * Geçici güvenlik ayarı. Giriş sistemi (sicil no + parola, 3 rol, session) Faz 1'de yazılacak.
 *
 * - /login artık React'in sayfasıdır: Spring'in varsayılan form login'i ve httpBasic kapalıdır.
 * - Statik dosyalar ve SPA yolları herkese açıktır; veri yalnızca /api üzerinden gelir.
 * - /api/health, Swagger ve api-docs açıktır; diğer /api/** istekleri oturum yoksa 401 döner
 *   (HTML'e yönlendirme yapılmaz).
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/health", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/api/**").authenticated()
                // Statik dosyalar (/, /index.html, /assets/**, favicon) ve SPA yolları (/login, /missions/5 ...)
                .anyRequest().permitAll())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
        return http.build();
    }
}
