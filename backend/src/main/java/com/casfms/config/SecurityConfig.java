package com.casfms.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.session.ConcurrentSessionFilter;
import org.springframework.security.web.session.HttpSessionEventPublisher;

import com.casfms.service.AppUserDetailsService;
import com.casfms.service.SystemSettingCache;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Güvenlik ayarları: oturum (session) tabanlı giriş, 4 rol, CSRF açık (REQ-AUTH-01..05).
 *
 * - /login React'in sayfasıdır: Spring'in form login'i ve httpBasic kapalı; giriş POST /api/auth/login ile yapılır.
 * - Statik dosyalar ve SPA yolları herkese açık; veri yalnızca /api üzerinden gelir.
 * - Oturumsuz /api isteği → 401 JSON, yetkisiz rol → 403 JSON.
 * - Askıya alma, rol değişikliği ve bakım modu açık oturumları sonlandırır: ConcurrentSessionFilter sonlandırılmış
 *   oturumu kapatır, CurrentUserFilter rolü güncel veriden doğrular (REQ-USER-02, REQ-USER-03, REQ-SYS-02).
 * - Bakım modu: SUPER_ADMIN dışındaki oturumlar → 503 JSON (REQ-SYS-02).
 * - CSRF: SPA yaklaşımı (XSRF-TOKEN çerezi → X-XSRF-TOKEN başlığı). /api/auth/login muaf.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /** Ayar önbelleği ve kullanıcı servisi ObjectProvider ile geç alınır: @WebMvcTest dilimlerinde veritabanı bileşenleri yoktur. */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper objectMapper,
                                                   ObjectProvider<SystemSettingCache> settings,
                                                   ObjectProvider<AppUserDetailsService> users,
                                                   SessionRegistry sessionRegistry) throws Exception {
        JsonSecurityErrorHandler errorHandler = new JsonSecurityErrorHandler(objectMapper);

        http
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable) // çıkış AuthController'da: POST /api/auth/logout
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
                .ignoringRequestMatchers("/api/auth/login"))
            .sessionManagement(session -> session
                .maximumSessions(-1) // sayı sınırı yok; yalnızca sonlandırılan oturumların yakalanması için
                .sessionRegistry(sessionRegistry)
                // Oturum bu noktada kapatılmıştır; istek oturumsuz devam eder: korunan uçlar 401 döner,
                // giriş isteği ve sayfa yenileme ise normal çalışır
                .expiredSessionStrategy(event ->
                    event.getFilterChain().doFilter(event.getRequest(), event.getResponse())))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/login", "/api/health").permitAll()
                // Dış hava durumu servisi simülasyonu (REQ-WX-01): gerçek dış servis gibi oturumsuz erişilir
                .requestMatchers("/api/mock-weather").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                // Pano role özeldir: SUPER_ADMIN'in kendi panosu vardır (REQ-DASH-02)
                .requestMatchers("/api/admin/dashboard").hasRole("ADMIN")
                .requestMatchers("/api/admin/**").hasAnyRole("ADMIN", "SUPER_ADMIN")
                .requestMatchers("/api/super-admin/**").hasRole("SUPER_ADMIN")
                .requestMatchers("/api/planner/**").hasRole("PLANNER")
                .requestMatchers("/api/pilot/**").hasRole("PILOT")
                .requestMatchers("/api/**").authenticated()
                // Statik dosyalar (/, /index.html, /assets/**, favicon) ve SPA yolları (/login, /admin ...)
                .anyRequest().permitAll())
            .addFilterAfter(new CurrentUserFilter(users::getObject), ConcurrentSessionFilter.class)
            // Yetki kurallarından önce: bakımdayken 403 yerine 503 dönsün
            .addFilterBefore(
                new MaintenanceModeFilter(() -> settings.getObject().isMaintenanceMode(), errorHandler),
                AuthorizationFilter.class)
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(errorHandler)
                .accessDeniedHandler(errorHandler));
        return http.build();
    }

    /** Açık oturumların listesi; giriş sırasında SessionService doldurur. */
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Süresi dolan veya çıkış yapılan oturumların SessionRegistry'den silinmesini sağlar. */
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    /** Parolalar BCrypt ile hash'lenir (REQ-AUTH-04). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
