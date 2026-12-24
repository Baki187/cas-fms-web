package com.casfms.config;

import java.io.IOException;
import java.util.Set;
import java.util.function.Supplier;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Her API isteğinde oturumdaki kullanıcıyı veritabanındaki güncel haliyle karşılaştırır (REQ-USER-02, REQ-USER-03).
 * Kullanıcı silinmiş, askıya alınmış veya rolü değişmişse oturum kapatılır; istek oturumsuz devam eder ve korunan
 * uçlarda 401 alır. Böylece sonraki yetki kuralları yalnızca güncel rolle çalışır; rol uygulama dışından
 * (doğrudan veritabanında) değiştirilse bile eski yetki kullanılamaz.
 *
 * Bean değildir (SecurityConfig oluşturur): Spring Boot, Filter bean'lerini güvenlik zincirinin dışına da ekler.
 */
class CurrentUserFilter extends OncePerRequestFilter {

    private static final PathPatternRequestMatcher.Builder PATHS = PathPatternRequestMatcher.withDefaults();
    /** Sağlık ucu herkese açıktır ve veritabanına bağlı olmamalıdır. */
    private static final RequestMatcher CHECKED_PATHS = new AndRequestMatcher(
        PATHS.matcher("/api/**"), new NegatedRequestMatcher(PATHS.matcher("/api/health")));

    private final Supplier<? extends UserDetailsService> users;
    private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    CurrentUserFilter(Supplier<? extends UserDetailsService> users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (CHECKED_PATHS.matches(request)) {
            // Anonim kimlik bu filtreden sonra atanır; burada null, oturum yok demektir
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && !isCurrent(authentication)) {
                logoutHandler.logout(request, response, authentication);
            }
        }
        chain.doFilter(request, response);
    }

    private boolean isCurrent(Authentication authentication) {
        try {
            UserDetails user = users.get().loadUserByUsername(authentication.getName());
            Set<String> currentRoles = AuthorityUtils.authorityListToSet(user.getAuthorities());
            return user.isEnabled()
                && currentRoles.equals(AuthorityUtils.authorityListToSet(authentication.getAuthorities()));
        } catch (UsernameNotFoundException e) {
            return false;
        }
    }
}
