package com.casfms.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.LoginRequest;
import com.casfms.dto.UserResponse;
import com.casfms.service.AuthService;
import com.casfms.service.SessionService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.tags.Tag;

/** Oturum tabanlı giriş / çıkış (REQ-AUTH-01, REQ-AUTH-02). */
@RestController
@Tag(name = "Kimlik Doğrulama")
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SessionService sessionService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();
    private final SecurityContextHolderStrategy securityContextHolderStrategy =
        SecurityContextHolder.getContextHolderStrategy();
    private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

    public AuthController(AuthService authService, SessionService sessionService) {
        this.authService = authService;
        this.sessionService = sessionService;
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request,
                              HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        AuthService.LoginResult result = authService.login(request);

        // Oturum sabitleme (session fixation) saldırısına karşı mevcut oturumun kimliği yenilenir
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }

        // Spring Security 6'da SecurityContext oturuma otomatik kaydedilmez; açıkça kaydediyoruz
        SecurityContext context = securityContextHolderStrategy.createEmptyContext();
        context.setAuthentication(result.authentication());
        securityContextHolderStrategy.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);
        sessionService.register(httpRequest.getSession().getId(), result.user().serviceNumber());

        return result.user();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication,
                                       HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        logoutHandler.logout(httpRequest, httpResponse, authentication); // oturumu geçersiz kılar
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {
        return authService.findUser(authentication.getName());
    }
}
