package com.casfms.aigen.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.ConflictException;
import com.casfms.exception.ForbiddenException;
import com.casfms.exception.GlobalExceptionHandler;
import com.casfms.exception.InvalidFieldException;
import com.casfms.exception.MaintenanceException;
import com.casfms.exception.NotFoundException;

@Tag("AI-AGENT")
class GlobalExceptionHandlerAiGenTest {

    private MockMvc mockMvc;

    @RestController
    static class TestController {
        @GetMapping("/not-found")
        public void notFound() { throw new NotFoundException("Bulunamadı"); }

        @GetMapping("/conflict")
        public void conflict() { throw new ConflictException("Çakışma"); }

        @GetMapping("/forbidden")
        public void forbidden() { throw new ForbiddenException("Yasak"); }

        @GetMapping("/business")
        public void business() { throw new BusinessRuleException("Kural hatası"); }

        @GetMapping("/invalid-field")
        public void invalidField() { throw new InvalidFieldException("email", "Geçersiz e-posta"); }

        @GetMapping("/maintenance")
        public void maintenance() { throw new MaintenanceException(); }

        @GetMapping("/data-integrity")
        public void dataIntegrity() { throw new DataIntegrityViolationException("db error"); }

        @GetMapping("/bad-credentials")
        public void badCredentials() { throw new BadCredentialsException("hatalı"); }

        @GetMapping("/disabled")
        public void disabled() { throw new DisabledException("askıda"); }

        @GetMapping("/auth")
        public void auth() { throw new AuthenticationServiceException("yetkisiz"); }

        @GetMapping("/access-denied")
        public void accessDenied() { throw new AccessDeniedException("erişim yok"); }

        @GetMapping("/unexpected")
        public void unexpected() { throw new RuntimeException("beklenmeyen"); }

        @PostMapping(value = "/json", consumes = MediaType.APPLICATION_JSON_VALUE)
        public void json(@RequestBody DummyDto dto) {}
    }

    record DummyDto(int value) {}

    @BeforeEach
    void setUp() {
        GlobalExceptionHandler advice = new GlobalExceptionHandler();
        this.mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(advice)
                .build();
    }

    @Test
    @DisplayName("Bulunamadı hatası 404 döndürür")
    void testNotFound() throws Exception {
        mockMvc.perform(get("/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Bulunamadı"));
    }

    @Test
    @DisplayName("Çakışma hatası 409 döndürür")
    void testConflict() throws Exception {
        mockMvc.perform(get("/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Çakışma"));
    }

    @Test
    @DisplayName("Yasak hata 403 döndürür")
    void testForbidden() throws Exception {
        mockMvc.perform(get("/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Yasak"));
    }

    @Test
    @DisplayName("İş kuralı hatası 422 döndürür")
    void testBusinessRule() throws Exception {
        mockMvc.perform(get("/business"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Kural hatası"));
    }

    @Test
    @DisplayName("Geçersiz alan hatası 400 ve alan detayını döndürür")
    void testInvalidField() throws Exception {
        mockMvc.perform(get("/invalid-field"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Geçersiz istek"))
                .andExpect(jsonPath("$.fieldErrors.email").value("Geçersiz e-posta"));
    }

    @Test
    @DisplayName("Bakım modu hatası 503 döndürür")
    void testMaintenance() throws Exception {
        mockMvc.perform(get("/maintenance"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    @DisplayName("Veritabanı kısıt ihlali 409 döndürür")
    void testDataIntegrity() throws Exception {
        mockMvc.perform(get("/data-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Kayıt başka verilerle çakışıyor"));
    }

    @Test
    @DisplayName("Kimlik bilgisi hatası 401 döndürür")
    void testBadCredentials() throws Exception {
        mockMvc.perform(get("/bad-credentials"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Sicil numarası veya parola hatalı"));
    }

    @Test
    @DisplayName("Askıya alınmış hesap 403 döndürür")
    void testDisabled() throws Exception {
        mockMvc.perform(get("/disabled"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Hesap askıya alınmış"));
    }

    @Test
    @DisplayName("Kimlik doğrulama hatası 401 döndürür")
    void testAuthentication() throws Exception {
        mockMvc.perform(get("/auth"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Oturum açmanız gerekiyor"));
    }

    @Test
    @DisplayName("Yetki yok hatası 403 döndürür")
    void testAccessDenied() throws Exception {
        mockMvc.perform(get("/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Bu işlem için yetkiniz yok"));
    }

    @Test
    @DisplayName("Beklenmeyen hata 500 döndürür")
    void testUnexpected() throws Exception {
        mockMvc.perform(get("/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Beklenmeyen bir hata oluştu"));
    }

    @Test
    @DisplayName("Desteklenmeyen HTTP metodu 405 döndürür")
    void testMethodNotAllowed() throws Exception {
        mockMvc.perform(post("/not-found"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.message").value("Bu adres için istek yöntemi desteklenmiyor"));
    }

    @Test
    @DisplayName("Desteklenmeyen içerik türü 415 döndürür")
    void testUnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/json")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("test"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.message").value("İçerik türü desteklenmiyor"));
    }

    @Test
    @DisplayName("Okunamayan gövde 400 döndürür")
    void testHttpMessageNotReadable() throws Exception {
        mockMvc.perform(post("/json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\":\"gecersiz-sayi\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Geçersiz istek"));
    }
}
