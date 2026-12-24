package com.casfms;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

/** Integration test: profil ve parola değiştirme (REQ-USER-06). Parola değişikliği test sonunda geri alınır. */
@Tag("REQ-USER-06")
class ProfileIT extends ApiTestSupport {

    private static final String NEW_PASSWORD = "YeniParola1";

    private ResultActions changePassword(MockHttpSession session, String current, String next, String confirm)
            throws Exception {
        return send(session, post("/api/profile/password"), """
            {"currentPassword": "%s", "newPassword": "%s", "newPasswordConfirm": "%s"}"""
            .formatted(current, next, confirm));
    }

    @Test
    @DisplayName("REQ-USER-06: Profil, oturumdaki kullanıcının bilgilerini döner; parola hash'i dönmez")
    void profile() throws Exception {
        mockMvc.perform(get("/api/profile").session(sessionOf(PILOT)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.serviceNumber").value(PILOT))
            .andExpect(jsonPath("$.fullName").value("Pilot Bir"))
            .andExpect(jsonPath("$.rank").value("Ütğm."))
            .andExpect(jsonPath("$.role").value("PILOT"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mockMvc.perform(get("/api/profile")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("REQ-USER-06: Parola değişince yeni parolayla giriş 200, eski parolayla 401")
    void newPasswordReplacesOld() throws Exception {
        changePassword(sessionOf(PILOT), PASSWORD, NEW_PASSWORD, NEW_PASSWORD).andExpect(status().isOk());

        login(PILOT, NEW_PASSWORD).andExpect(status().isOk());
        login(PILOT, PASSWORD).andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/audit-logs").session(sessionOf(ADMIN)))
            .andExpect(jsonPath("$[0].action").value("PASSWORD_CHANGED"))
            .andExpect(jsonPath("$[0].actorServiceNumber").value(PILOT))
            .andExpect(jsonPath("$[0].targetServiceNumber").value(PILOT));
    }

    @Test
    @DisplayName("REQ-USER-06: Diğer açık oturumlar sonlanır, parolayı değiştiren oturum devam eder")
    void otherSessionsAreTerminated() throws Exception {
        MockHttpSession current = sessionOf(PILOT);
        MockHttpSession otherDevice = sessionOf(PILOT);
        MockHttpSession otherUser = sessionOf(PLANNER);

        changePassword(current, PASSWORD, NEW_PASSWORD, NEW_PASSWORD).andExpect(status().isOk());

        mockMvc.perform(get("/api/profile").session(current)).andExpect(status().isOk());
        mockMvc.perform(get("/api/profile").session(otherDevice)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/profile").session(otherUser)).andExpect(status().isOk());
    }

    @ParameterizedTest(name = "mevcut {0}, yeni {1}, tekrar {2} → {3}: {4}")
    @CsvSource({
        "Yanlis123!, YeniParola1, YeniParola1, currentPassword,    Mevcut parola hatalı",
        "Test1234!,  1234567,     1234567,     newPassword,        Parola en az 8 karakter olmalıdır",
        "Test1234!,  Test1234!,   Test1234!,   newPassword,        Yeni parola mevcut paroladan farklı olmalıdır",
        "Test1234!,  YeniParola1, YeniParola2, newPasswordConfirm, Parolalar eşleşmiyor"
    })
    @DisplayName("REQ-USER-06: Kural ihlali 400 + ilgili alanın mesajı; eski parola geçerli kalır")
    void invalidRequests(String current, String next, String confirm, String field, String message) throws Exception {
        changePassword(sessionOf(PILOT), current, next, confirm)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors." + field).value(message));

        login(PILOT, PASSWORD).andExpect(status().isOk());
    }
}
