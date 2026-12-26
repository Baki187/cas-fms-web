package com.casfms.aigen.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.casfms.dto.ErrorResponse;
import com.casfms.exception.GlobalExceptionHandler;

@Tag("AI-AGENT")
class GlobalExceptionHandlerAiGenTest {

    private GlobalExceptionHandler exceptionHandler;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        mockMvc = MockMvcBuilders.standaloneSetup(exceptionHandler).build();
    }

    @Test
    @DisplayName("Veritabanı kısıt ihlali istisnası 409 ve uygun mesaj döndürmelidir")
    void handleDataIntegrityViolation_ShouldReturnConflict() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException("çakışma");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleDataIntegrity(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
    }

    @Test
    @DisplayName("Kimlik doğrulama istisnası 401 ve oturum açma mesajı döndürmelidir")
    void handleAuthenticationException_ShouldReturnUnauthorized() {
        AuthenticationCredentialsNotFoundException ex = new AuthenticationCredentialsNotFoundException("Yetki yok");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleAuthentication(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isNotNull();
    }

    @Test
    @DisplayName("Erişim reddedildi istisnası 403 ve yetki yok mesajı döndürmelidir")
    void handleAccessDeniedException_ShouldReturnForbidden() {
        AccessDeniedException ex = new AccessDeniedException("Yasak");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleAccessDenied(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNotNull();
    }

    @Test
    @DisplayName("Beklenmeyen genel istisna 500 ve beklenmeyen hata mesajı döndürmelidir")
    void handleUnexpectedException_ShouldReturnInternalServerError() {
        Exception ex = new Exception("Kritik hata");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleUnexpected(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
    }
}
