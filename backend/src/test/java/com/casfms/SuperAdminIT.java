package com.casfms;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import com.casfms.repository.UserRepository;

/** Integration test: yetki hiyerarşisi ve sistem ayarları (REQ-USER-04, REQ-USER-05, REQ-SYS-01..03). */
class SuperAdminIT extends ApiTestSupport {

    private static final String SUPER_ADMIN = "900001";
    private static final String MAINTENANCE = "Sistem bakımda. Lütfen daha sonra tekrar deneyin.";

    @Autowired private UserRepository userRepository;

    private long userId(String serviceNumber) {
        return userRepository.findByServiceNumber(serviceNumber).orElseThrow().getId();
    }

    private static String newUser(String serviceNumber, String role) {
        return """
            {"serviceNumber": "%s", "fullName": "Yeni Yönetici", "rank": "Yzb.", "role": "%s",
             "password": "Parola123!"}""".formatted(serviceNumber, role);
    }

    private ResultActions suspend(MockHttpSession session, String serviceNumber) throws Exception {
        return send(session, patch("/api/admin/users/{id}/status", userId(serviceNumber)), """
            {"active": false}""");
    }

    private ResultActions changeRole(MockHttpSession session, String serviceNumber, String role) throws Exception {
        return send(session, patch("/api/admin/users/{id}/role", userId(serviceNumber)), """
            {"role": "%s"}""".formatted(role));
    }

    private ResultActions setSetting(MockHttpSession session, String key, String value) throws Exception {
        return send(session, put("/api/super-admin/settings/{key}", key), """
            {"value": "%s"}""".formatted(value));
    }

    private static MockHttpServletRequest withClosedSessionCookie(MockHttpServletRequest request) {
        request.setRequestedSessionId("kapanmis-oturum");
        request.setRequestedSessionIdValid(false);
        return request;
    }

    // --- Yetki hiyerarşisi ---

    @Test
    @Tag("REQ-USER-04")
    @DisplayName("REQ-USER-04: ADMIN, SUPER_ADMIN'i askıya alamaz → 403")
    void adminCannotSuspendSuperAdmin() throws Exception {
        suspend(sessionOf(ADMIN), SUPER_ADMIN)
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("Bu kullanıcı üzerinde yetkiniz yok"));
    }

    @Test
    @Tag("REQ-USER-04")
    @DisplayName("REQ-USER-04: ADMIN yeni ADMIN ekleyemez, kimseye ADMIN rolü veremez → 403")
    void adminCannotCreateOrAssignAdmin() throws Exception {
        MockHttpSession admin = sessionOf(ADMIN);

        send(admin, post("/api/admin/users"), newUser("400002", "ADMIN"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("Bu rolü atama yetkiniz yok"));
        send(admin, post("/api/super-admin/admins"), newUser("400002", "ADMIN"))
            .andExpect(status().isForbidden());
        changeRole(admin, PILOT, "ADMIN")
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("Bu rolü atama yetkiniz yok"));
    }

    @Test
    @Tag("REQ-USER-04")
    @DisplayName("REQ-USER-04: SUPER_ADMIN yeni ADMIN ekler, o kullanıcı giriş yapabilir")
    void superAdminCreatesAdmin() throws Exception {
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);

        send(superAdmin, post("/api/super-admin/admins"), newUser("400002", "ADMIN"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("ADMIN"));

        login("400002", "Parola123!")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ADMIN"));
        send(superAdmin, get("/api/super-admin/admins"), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].serviceNumber", contains(ADMIN, "400002", SUPER_ADMIN)));
    }

    @Test
    @Tag("REQ-USER-04")
    @DisplayName("REQ-USER-04: Yönetici ekleme ucu PLANNER / PILOT rolünü kabul etmez → 422")
    void adminEndpointRejectsOtherRoles() throws Exception {
        send(sessionOf(SUPER_ADMIN), post("/api/super-admin/admins"), newUser("400002", "PILOT"))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @Tag("REQ-USER-03")
    @Tag("REQ-USER-05")
    @DisplayName("REQ-USER-03, REQ-USER-05: SUPER_ADMIN kendini askıya alamaz → 422 (kendi hesabı kuralı)")
    void superAdminCannotSuspendSelf() throws Exception {
        suspend(sessionOf(SUPER_ADMIN), SUPER_ADMIN)
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.message").value("Kendi hesabınızı askıya alamazsınız"));
    }

    @Test
    @Tag("REQ-USER-05")
    @DisplayName("REQ-USER-05: Tek SUPER_ADMIN'in rolü düşürülemez → 422; ikincisi eklenince düşürülebilir")
    void lastSuperAdminCannotBeDemoted() throws Exception {
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);

        changeRole(superAdmin, SUPER_ADMIN, "ADMIN")
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.message").value("Sistemde en az bir aktif süper yönetici kalmalı"));

        send(superAdmin, post("/api/super-admin/admins"), newUser("900002", "SUPER_ADMIN"))
            .andExpect(status().isCreated());
        changeRole(superAdmin, SUPER_ADMIN, "ADMIN")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    // --- Sistem ayarları ---

    @Test
    @Tag("REQ-SYS-02")
    @DisplayName("REQ-SYS-02: Bakım modunda PLANNER girişi 503, SUPER_ADMIN girişi 200; kapatılınca PLANNER girebilir")
    void maintenanceModeBlocksLogin() throws Exception {
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);

        setSetting(superAdmin, "maintenance_mode", "true").andExpect(status().isOk());

        login(PLANNER, PASSWORD)
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.status").value(503))
            .andExpect(jsonPath("$.message").value(MAINTENANCE));
        login(PLANNER, "YanlisParola1").andExpect(status().isUnauthorized());
        login(SUPER_ADMIN, PASSWORD).andExpect(status().isOk());

        setSetting(superAdmin, "maintenance_mode", "false").andExpect(status().isOk());
        login(PLANNER, PASSWORD).andExpect(status().isOk());
    }

    @Test
    @Tag("REQ-SYS-02")
    @DisplayName("REQ-SYS-02: Bakım modu açılınca SUPER_ADMIN dışındaki oturumlar kapanır; kapanan oturumun çerezi 503 alır")
    void maintenanceModeBlocksOpenSessions() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        MockHttpSession admin = sessionOf(ADMIN);
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);
        send(planner, get("/api/planner/ping"), null).andExpect(status().isOk());

        setSetting(superAdmin, "maintenance_mode", "true").andExpect(status().isOk());

        send(planner, get("/api/planner/ping"), null).andExpect(status().isUnauthorized());
        send(admin, get("/api/admin/users"), null).andExpect(status().isUnauthorized());
        send(superAdmin, get("/api/admin/users"), null).andExpect(status().isOk());
        mockMvc.perform(get("/api/planner/ping")).andExpect(status().isUnauthorized()); // oturumsuz: her zamanki 401

        // Tarayıcı kapanan oturumun çerezini göndermeye devam eder (MockMvc bunu kendiliğinden taklit etmez)
        mockMvc.perform(get("/api/planner/ping").with(SuperAdminIT::withClosedSessionCookie))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.message").value(MAINTENANCE));
        mockMvc.perform(get("/api/health").with(SuperAdminIT::withClosedSessionCookie)).andExpect(status().isOk());
    }

    @Test
    @Tag("REQ-SYS-01")
    @DisplayName("REQ-SYS-01: Duyuru aktif edilince PILOT metni görür; aktif değilken boş")
    void activeAnnouncementIsVisible() throws Exception {
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);
        MockHttpSession pilot = sessionOf(PILOT);

        setSetting(superAdmin, "announcement_text", "Bu akşam bakım yapılacaktır").andExpect(status().isOk());
        send(pilot, get("/api/system/announcement"), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.text").value(""));

        setSetting(superAdmin, "announcement_active", "true").andExpect(status().isOk());
        send(pilot, get("/api/system/announcement"), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.text").value("Bu akşam bakım yapılacaktır"));

        mockMvc.perform(get("/api/system/announcement")).andExpect(status().isUnauthorized());
    }

    @Test
    @Tag("REQ-SYS-02")
    @DisplayName("REQ-SYS-02: Geçersiz ayar değeri → 400 ve alan bazlı hata; bilinmeyen ayar → 404")
    void invalidSettingValue() throws Exception {
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);

        setSetting(superAdmin, "maintenance_mode", "evet")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Geçersiz istek"))
            .andExpect(jsonPath("$.fieldErrors.value").value("Değer yalnızca \"true\" veya \"false\" olabilir"));
        send(superAdmin, put("/api/super-admin/settings/maintenance_mode"), "{}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.value").value("Değer zorunludur"));
        setSetting(superAdmin, "yok", "true").andExpect(status().isNotFound());
        setSetting(sessionOf(ADMIN), "maintenance_mode", "true").andExpect(status().isForbidden());
    }

    @Test
    @Tag("REQ-SYS-03")
    @DisplayName("REQ-SYS-03: Ayar değişikliği SUPER_ADMIN'in audit-logs'unda görünür, ADMIN'inkinde görünmez")
    void settingChangeAppearsInAuditLog() throws Exception {
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);
        setSetting(superAdmin, "announcement_active", "true").andExpect(status().isOk());

        send(superAdmin, get("/api/admin/audit-logs"), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].action").value("SETTING_CHANGED"))
            .andExpect(jsonPath("$[0].actorServiceNumber").value(SUPER_ADMIN))
            .andExpect(jsonPath("$[0].settingKey").value("announcement_active"))
            .andExpect(jsonPath("$[0].oldValue").value("false"))
            .andExpect(jsonPath("$[0].newValue").value("true"));
        send(sessionOf(ADMIN), get("/api/admin/audit-logs"), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].action", not(hasItem("SETTING_CHANGED"))));
    }

    @Test
    @Tag("REQ-USER-04")
    @DisplayName("REQ-USER-04: ADMIN denetim kayıtlarında yalnızca hedefi PLANNER / PILOT olanları görür")
    void adminSeesOnlyManagedUsersInAuditLog() throws Exception {
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);
        MockHttpSession admin = sessionOf(ADMIN);
        send(superAdmin, post("/api/super-admin/admins"), newUser("400002", "ADMIN")).andExpect(status().isCreated());
        suspend(superAdmin, PILOT).andExpect(status().isOk());
        suspend(superAdmin, "400002").andExpect(status().isOk());

        send(superAdmin, get("/api/admin/audit-logs"), null)
            .andExpect(jsonPath("$[0].targetServiceNumber").value("400002"))
            .andExpect(jsonPath("$[1].targetServiceNumber").value(PILOT));
        send(admin, get("/api/admin/audit-logs"), null)
            .andExpect(jsonPath("$[0].targetServiceNumber").value(PILOT))
            .andExpect(jsonPath("$[*].targetServiceNumber", not(hasItem("400002"))));
    }
}
