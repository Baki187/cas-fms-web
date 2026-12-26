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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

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
        public void notFound() {
            throw new NotFoundException("Bulunamadı");
        }

        @GetMapping("/conflict")
        public void conflict() {
            throw new ConflictException("Çakışma");
        }

        @GetMapping("/forbidden")
        public void forbidden() {
            throw new ForbiddenException("Yasak");
        }

        @GetMapping("/business")
        public void business() {
            throw new BusinessRuleException("Kural hatası");
        }

        @GetMapping("/invalid-field")
        public void invalidField() {
            throw new InvalidFieldException("alanAdi", "Geçersiz alan");
        }

        @GetMapping("/maintenance")
        public void maintenance() {
            throw new MaintenanceException();
        }

        @GetMapping("/data-integrity")
        public void dataIntegrity() {
            throw new DataIntegrityViolationException("DB hata");
        }

        @GetMapping("/bad-credentials")
        public void badCredentials() {
            throw new BadCredentialsException("Hatalı kimlik");
        }

        @GetMapping("/disabled")
        public void disabled() {
            throw new DisabledException("Askıda");
        }

        @GetMapping("/authentication")
        public void authentication() {
            throw new AuthenticationException("Auth hata") {};
        }

        @GetMapping("/access-denied")
        public void accessDenied() {
            throw new AccessDeniedException("Erişim reddedildi");
        }

        @GetMapping("/unexpected")
        public void unexpected() {
            throw new RuntimeException("Beklenmeyen");
        }

        @PostMapping("/valid")
        public void valid(@RequestBody String body) {}
    }

    @BeforeEach
    void setUp() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        this.mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(handler)
                .build();
    }

    @Test
    @DisplayName("Bulunamadı istisnası 404 durum kodu ve doğru hata mesajı döndürmelidir")
    void testHandleNotFound() throws Exception {
        mockMvc.perform(get("/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Bulunamadı"));
    }

    @Test
    @DisplayName("Çakışma istisnası 409 durum kodu ve doğru hata mesajı döndürmelidir")
    void testHandleConflict() throws Exception {
        mockMvc.perform(get("/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Çakışma"));
    }

    @Test
    @DisplayName("Yasak istisnası 403 durum kodu ve doğru hata mesajı döndürmelidir")
    void testHandleForbidden() throws Exception {
        mockMvc.perform(get("/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Yasak"));
    }

    @Test
    @DisplayName("İş kuralı istisnası 422 durum kodu ve doğru hata mesajı döndürmelidir")
    void testHandleBusinessRule() throws Exception {
        mockMvc.perform(get("/business"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Kural hatası"));
    }

    @Test
    @DisplayName("Geçersiz alan istisnası 400 durum kodu, genel mesaj ve alan hataları döndürmelidir")
    void testHandleInvalidField() throws Exception {
        mockMvc.perform(get("/invalid-field"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Geçersiz istek"))
                .andExpect(jsonPath("$.fieldErrors.alanAdi").value("Geçersiz alan"));
    }

    @Test
    @DisplayName("Bakım istisnası 503 durum kodu ve doğru hata mesajı döndürmelidir")
    void testHandleMaintenance() throws Exception {
        mockMvc.perform(get("/maintenance"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("Sistem bakımda. Lütfen daha sonra tekrar deneyin."));
    }

    @Test
    @DisplayName("Veritabanı kısıt ihlali 409 durum kodu ve çakışma mesajı döndürmelidir")
    void testHandleDataIntegrity() throws Exception {
        mockMvc.perform(get("/data-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Kayıt başka verilerle çakışıyor"));
    }

    @Test
    @DisplayName("Hatalı kimlik bilgisi 401 durum kodu ve uygun mesaj döndürmelidir")
    void testHandleBadCredentials() throws Exception {
        mockMvc.perform(get("/bad-credentials"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Sicil numarası veya parola hatalı"));
    }

    @Test
    @DisplayName("Askıya alınmış hesap 403 durum kodu ve uygun mesaj döndürmelidir")
    void testHandleDisabled() throws Exception {
        mockMvc.perform(get("/disabled"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Hesap askıya alınmış"));
    }

    @Test
    @DisplayName("Kimlik doğrulama istisnası 401 durum kodu ve oturum açma mesajı döndürmelidir")
    void testHandleAuthentication() throws Exception {
        mockMvc.perform(get("/authentication"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Oturum açmanız gerekiyor"));
    }

    @Test
    @DisplayName("Erişim reddedildi istisnası 403 durum kodu ve yetki mesajı döndürmelidir")
    void testHandleAccessDenied() throws Exception {
        mockMvc.perform(get("/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Bu işlem için yetkiniz yok"));
    }

    @Test
    @DisplayName("Beklenmeyen hata 500 durum kodu ve genel hata mesajı döndürmelidir")
    void testHandleUnexpected() throws Exception {
        mockMvc.perform(get("/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("Beklenmeyen bir hata oluştu"));
    }

    @Test
    @DisplayName("Desteklenmeyen HTTP metodu 405 durum kodu döndürmelidir")
    void testHandleMethodNotSupported() throws Exception {
        mockMvc.perform(post("/not-found"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.message").value("Bu adres için istek yöntemi desteklenmiyor"));
    }

    @Test
    @DisplayName("Desteklenmeyen medya türü 415 durum kodu döndürmelidir")
    void testHandleMediaTypeNotSupported() throws Exception {
        mockMvc.perform(post("/valid").contentType("application/xml").content("<xml/>"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.message").value("İçerik türü desteklenmiyor"));
    }
}
