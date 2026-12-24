package com.casfms.config;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import com.casfms.exception.MaintenanceException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Bakım modu açıkken SUPER_ADMIN dışındaki oturumların API çağrılarını 503 ile reddeder (REQ-SYS-02).
 * Bakım modu açılırken sonlandırılan oturumun çerezini taşıyan istekler de 503 alır; frontend böylece bakım mesajını
 * gösterebilir. Oturumsuz istekler buradan geçer; onları her zamanki gibi yetki kuralları karşılar (401).
 * Giriş isteğindeki bakım kontrolü AuthService'tedir.
 *
 * Bean değildir (SecurityConfig oluşturur): Spring Boot, Filter bean'lerini güvenlik zincirinin dışına da ekler.
 */
class MaintenanceModeFilter extends OncePerRequestFilter {

    private static final String SUPER_ADMIN = "ROLE_SUPER_ADMIN";
    private static final PathPatternRequestMatcher.Builder PATHS = PathPatternRequestMatcher.withDefaults();
    private static final RequestMatcher BLOCKED_PATHS = new AndRequestMatcher(
        PATHS.matcher("/api/**"),
        new NegatedRequestMatcher(new OrRequestMatcher(
            PATHS.matcher("/api/health"),
            PATHS.matcher("/api/auth/login"),
            PATHS.matcher("/api/auth/logout"),
            PATHS.matcher("/api/auth/me"))));

    /** Bakım modunun o anki durumu. */
    interface MaintenanceStatus {
        boolean isActive();
    }

    private final MaintenanceStatus maintenance;
    private final JsonSecurityErrorHandler errorHandler;

    MaintenanceModeFilter(MaintenanceStatus maintenance, JsonSecurityErrorHandler errorHandler) {
        this.maintenance = maintenance;
        this.errorHandler = errorHandler;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (BLOCKED_PATHS.matches(request) && (isRegularUser() || hasClosedSession(request)) && maintenance.isActive()) {
            errorHandler.write(response, HttpStatus.SERVICE_UNAVAILABLE, MaintenanceException.MESSAGE);
            return;
        }
        chain.doFilter(request, response);
    }

    /** Çerezdeki oturum artık geçerli değil (sonlandırılmış veya süresi dolmuş). */
    private boolean hasClosedSession(HttpServletRequest request) {
        return request.getRequestedSessionId() != null && !request.isRequestedSessionIdValid();
    }

    /** Giriş yapmış ama SUPER_ADMIN olmayan kullanıcı. */
    private boolean isRegularUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
            && !(authentication instanceof AnonymousAuthenticationToken)
            && authentication.getAuthorities().stream().noneMatch(a -> SUPER_ADMIN.equals(a.getAuthority()));
    }
}
