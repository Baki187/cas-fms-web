package com.casfms.config;

import java.util.function.Supplier;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.util.StringUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Spring Security resmi dokümanındaki "Single-Page Applications" CSRF tarifi.
 *
 * - Frontend, XSRF-TOKEN çerezindeki ham değeri X-XSRF-TOKEN başlığıyla gönderir → düz karşılaştırma.
 * - Sunucu tarafında üretilen sayfalar/formlar için (başlık yoksa) BREACH korumalı XOR çözümleme kullanılır.
 * - handle() her istekte token'ı yükler; böylece XSRF-TOKEN çerezi ilk istekte (örn. GET /api/auth/me) yazılır.
 */
final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {

    private final CsrfTokenRequestHandler plain = new CsrfTokenRequestAttributeHandler();
    private final CsrfTokenRequestHandler xor = new XorCsrfTokenRequestAttributeHandler();

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, Supplier<CsrfToken> csrfToken) {
        this.xor.handle(request, response, csrfToken);
        // Ertelenmiş (deferred) token'ı yükle → çerez yanıta yazılır
        csrfToken.get();
    }

    @Override
    public String resolveCsrfTokenValue(HttpServletRequest request, CsrfToken csrfToken) {
        String headerValue = request.getHeader(csrfToken.getHeaderName());
        return (StringUtils.hasText(headerValue) ? this.plain : this.xor).resolveCsrfTokenValue(request, csrfToken);
    }
}
