package com.casfms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Integration test (Failsafe, gerçek PostgreSQL + tam güvenlik zinciri, MockMvc).
 * Demo kullanıcılar ve parolaları: docs/seed-data.md (parola: Test1234!).
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthIT extends IntegrationTestBase {

    private static final String PASSWORD = "Test1234!";
    private static final String BAD_CREDENTIALS = "Sicil numarası veya parola hatalı";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private ResultActions login(String serviceNumber, String password) throws Exception {
        String body = """
            {"serviceNumber": "%s", "password": "%s"}
            """.formatted(serviceNumber, password);
        return mockMvc.perform(post("/api/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
    }

    /** Başarılı girişin oturumunu döndürür; sonraki isteklerde .session(...) ile kullanılır. */
    private MockHttpSession loginAndGetSession(String serviceNumber) throws Exception {
        MockHttpSession session = (MockHttpSession) login(serviceNumber, PASSWORD)
            .andExpect(status().isOk())
            .andReturn().getRequest().getSession(false);
        assertThat(session).isNotNull();
        return session;
    }

    /**
     * Tarayıcıdaki SPA gibi davranır: herhangi bir GET isteğinin yanıtındaki XSRF-TOKEN çerezini alır.
     * Değiştirici isteklerde bu çerez + aynı değerde X-XSRF-TOKEN başlığı gönderilir.
     */
    private Cookie fetchXsrfCookie(MockHttpSession session) throws Exception {
        Cookie cookie = mockMvc.perform(get("/api/health").session(session))
            .andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
        "900001, SUPER_ADMIN, Süper Yönetici",
        "100001, ADMIN,   Sistem Yöneticisi",
        "200001, PLANNER, Planlama Subayı Bir",
        "300001, PILOT,   Pilot Bir"
    })
    @Tag("REQ-AUTH-01")
    @Tag("REQ-AUTH-03")
    @DisplayName("REQ-AUTH-01, REQ-AUTH-03: Dört rolün her biriyle başarılı giriş → 200 ve doğru rol")
    void successfulLoginForEachRole(String serviceNumber, String role, String fullName) throws Exception {
        MockHttpSession session = (MockHttpSession) login(serviceNumber, PASSWORD)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.serviceNumber").value(serviceNumber))
            .andExpect(jsonPath("$.role").value(role))
            .andExpect(jsonPath("$.fullName").value(fullName))
            .andExpect(jsonPath("$.passwordHash").doesNotExist())
            .andReturn().getRequest().getSession(false);

        // Oturum gerçekten kaydedildi mi? /me aynı kullanıcıyı döndürmeli
        mockMvc.perform(get("/api/auth/me").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.serviceNumber").value(serviceNumber))
            .andExpect(jsonPath("$.role").value(role));
    }

    @Test
    @Tag("REQ-AUTH-01")
    @DisplayName("REQ-AUTH-01: Yanlış parola → 401 ve genel hata mesajı")
    void wrongPasswordReturns401() throws Exception {
        login("200001", "YanlisParola1")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value(BAD_CREDENTIALS));
    }

    @Test
    @Tag("REQ-AUTH-01")
    @DisplayName("REQ-AUTH-01: Olmayan sicil no → 401 ve aynı mesaj (hangisinin yanlış olduğu söylenmez)")
    void unknownServiceNumberReturns401WithSameMessage() throws Exception {
        login("999999", PASSWORD)
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value(BAD_CREDENTIALS));
    }

    @Test
    @Tag("REQ-AUTH-01")
    @DisplayName("REQ-AUTH-01: Geçersiz biçimli sicil no → 400 ve alan bazlı hata")
    void invalidServiceNumberReturns400() throws Exception {
        login("12a", PASSWORD)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.serviceNumber").value("Sicil numarası 6–10 haneli rakamlardan oluşmalıdır"));
    }

    @Test
    @Tag("REQ-AUTH-02")
    @DisplayName("REQ-AUTH-02: Askıdaki hesap (300003) doğru parolayla → 403 \"Hesap askıya alınmış\"")
    void suspendedUserReturns403() throws Exception {
        login("300003", PASSWORD)
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("Hesap askıya alınmış"));
    }

    @Test
    @Tag("REQ-AUTH-02")
    @DisplayName("REQ-AUTH-02: Askıdaki hesap yanlış parolayla → 401 (askı durumu sızdırılmaz)")
    void suspendedUserWithWrongPasswordReturns401() throws Exception {
        login("300003", "YanlisParola1")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value(BAD_CREDENTIALS));
    }

    @Test
    @DisplayName("Oturumsuz GET /api/auth/me → 401 JSON")
    void meWithoutSessionReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").exists());
    }

    @ParameterizedTest(name = "{0} → /api/{1}/ping = {2}")
    @CsvSource({
        "900001, super-admin, 200",
        "900001, admin,       200",
        "900001, planner,     403",
        "900001, pilot,       403",
        "100001, super-admin, 403",
        "100001, admin,       200",
        "100001, planner,     403",
        "100001, pilot,       403",
        "200001, super-admin, 403",
        "200001, admin,       403",
        "200001, planner,     200",
        "200001, pilot,       403",
        "300001, super-admin, 403",
        "300001, admin,       403",
        "300001, planner,     403",
        "300001, pilot,       200"
    })
    @Tag("REQ-AUTH-03")
    @Tag("REQ-AUTH-05")
    @DisplayName("REQ-AUTH-03, REQ-AUTH-05: Rol matrisi (4 rol × 4 uç) — SUPER_ADMIN admin ucuna da erişir")
    void roleMatrix(String serviceNumber, String area, int expectedStatus) throws Exception {
        MockHttpSession session = loginAndGetSession(serviceNumber);

        mockMvc.perform(get("/api/" + area + "/ping").session(session))
            .andExpect(status().is(expectedStatus))
            .andExpect(expectedStatus == 200
                ? jsonPath("$.pong").value(area.toUpperCase(Locale.ROOT).replace('-', '_'))
                : jsonPath("$.message").value("Bu işlem için yetkiniz yok"));
    }

    @Test
    @DisplayName("Çıkıştan sonra GET /api/auth/me → 401")
    void meAfterLogoutReturns401() throws Exception {
        MockHttpSession session = loginAndGetSession("200001");

        Cookie xsrf = fetchXsrfCookie(session);

        mockMvc.perform(post("/api/auth/logout").session(session)
                .cookie(xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue()))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me").session(session))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("CSRF token'sız çıkış isteği → 403 (değiştirici istekler CSRF ile korunur)")
    void logoutWithoutCsrfIsRejected() throws Exception {
        MockHttpSession session = loginAndGetSession("200001");

        mockMvc.perform(post("/api/auth/logout").session(session))
            .andExpect(status().isForbidden());
    }

    @Test
    @Tag("REQ-AUTH-04")
    @DisplayName("REQ-AUTH-04: Veritabanında düz metin parola yok; hepsi BCrypt formatında")
    void allPasswordsAreBcrypt() {
        var hashes = jdbcTemplate.queryForList("SELECT password_hash FROM app_user", String.class);

        assertThat(hashes).isNotEmpty().allSatisfy(hash -> {
            assertThat(hash).matches("^\\$2[ab]\\$\\d{2}\\$.{53}$");
            assertThat(hash).isNotEqualTo(PASSWORD);
        });
    }
}
