package com.casfms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;

import com.casfms.repository.UserRepository;

import jakarta.persistence.EntityManager;

/**
 * Integration test: yetkisi değişen kullanıcının açık oturumu eski yetkiyle devam edemez.
 * Rol, askı ve bakım modu değişiklikleri @Transactional (ApiTestSupport) ile test sonunda geri alınır.
 */
class SessionTerminationIT extends ApiTestSupport {

    private static final String SUPER_ADMIN = "900001";

    @Autowired private UserRepository userRepository;
    @Autowired private SessionRegistry sessionRegistry;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;

    private long userId(String serviceNumber) {
        return userRepository.findByServiceNumber(serviceNumber).orElseThrow().getId();
    }

    private void suspend(String actor, String serviceNumber) throws Exception {
        send(sessionOf(actor), patch("/api/admin/users/{id}/status", userId(serviceNumber)), """
            {"active": false}""").andExpect(status().isOk());
    }

    private void changeRole(String actor, String serviceNumber, String role) throws Exception {
        send(sessionOf(actor), patch("/api/admin/users/{id}/role", userId(serviceNumber)), """
            {"role": "%s"}""".formatted(role)).andExpect(status().isOk());
    }

    private void openMaintenance(MockHttpSession superAdmin) throws Exception {
        send(superAdmin, put("/api/super-admin/settings/maintenance_mode"), """
            {"value": "true"}""").andExpect(status().isOk());
    }

    private boolean isExpired(MockHttpSession session) {
        SessionInformation information = sessionRegistry.getSessionInformation(session.getId());
        assertThat(information).as("Oturum girişte SessionRegistry'ye kaydedilmeli").isNotNull();
        return information.isExpired();
    }

    @Test
    @Tag("REQ-USER-03")
    @DisplayName("REQ-USER-03: Askıya alınan pilotun tüm açık oturumları sonlanır; sonraki isteği 401")
    void suspendedUserLosesOpenSessions() throws Exception {
        MockHttpSession first = sessionOf(PILOT);
        MockHttpSession second = sessionOf(PILOT); // ikinci cihaz
        MockHttpSession otherPilot = sessionOf("300002");
        mockMvc.perform(get("/api/pilot/ping").session(first)).andExpect(status().isOk());

        suspend(ADMIN, PILOT);

        assertThat(isExpired(first)).isTrue();
        assertThat(isExpired(second)).isTrue();
        mockMvc.perform(get("/api/pilot/ping").session(first))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));
        mockMvc.perform(get("/api/auth/me").session(second)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/pilot/ping").session(otherPilot)).andExpect(status().isOk());
    }

    @Test
    @Tag("REQ-USER-02")
    @DisplayName("REQ-USER-02: Rolü PILOT yapılan planlamacının sonraki isteği 401; yeniden girişte PILOT olur")
    void roleChangeTerminatesSession() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        mockMvc.perform(get("/api/planner/ping").session(planner)).andExpect(status().isOk());

        changeRole(ADMIN, PLANNER, "PILOT");

        assertThat(isExpired(planner)).isTrue();
        mockMvc.perform(get("/api/planner/ping").session(planner)).andExpect(status().isUnauthorized());

        MockHttpSession pilot = sessionOf(PLANNER);
        mockMvc.perform(get("/api/auth/me").session(pilot))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("PILOT"));
        mockMvc.perform(get("/api/pilot/ping").session(pilot)).andExpect(status().isOk());
        mockMvc.perform(get("/api/planner/ping").session(pilot)).andExpect(status().isForbidden());
    }

    @Test
    @Tag("REQ-USER-02")
    @Tag("REQ-AUTH-05")
    @DisplayName("REQ-USER-02, REQ-AUTH-05: Rol veritabanında değişirse Sistem Ayarları oturumdaki eski role güvenmez → 401")
    void staleRoleInSessionIsNotTrusted() throws Exception {
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);
        mockMvc.perform(get("/api/super-admin/settings").session(superAdmin)).andExpect(status().isOk());

        // Uygulama dışından değişiklik: SessionRegistry haberdar olmaz, güncel veri kontrolü yakalamalı
        jdbcTemplate.update("UPDATE app_user SET role = 'ADMIN' WHERE service_number = ?", SUPER_ADMIN);
        entityManager.clear();

        assertThat(isExpired(superAdmin)).isFalse();
        mockMvc.perform(get("/api/super-admin/settings").session(superAdmin)).andExpect(status().isUnauthorized());
    }

    @Test
    @Tag("REQ-SYS-02")
    @DisplayName("REQ-SYS-02: Bakım modu açılınca planlamacının oturumu sonlanır; sonraki isteği 401 veya 503")
    void maintenanceTerminatesOtherSessions() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        mockMvc.perform(get("/api/planner/ping").session(planner)).andExpect(status().isOk());

        openMaintenance(sessionOf(SUPER_ADMIN));

        assertThat(isExpired(planner)).isTrue();
        int status = mockMvc.perform(get("/api/planner/ping").session(planner)).andReturn().getResponse().getStatus();
        assertThat(status).isIn(401, 503);
    }

    @Test
    @Tag("REQ-SYS-02")
    @DisplayName("REQ-SYS-02: SUPER_ADMIN bakım modu açıkken oturumunu korur")
    void superAdminKeepsSessionDuringMaintenance() throws Exception {
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);
        MockHttpSession otherDevice = sessionOf(SUPER_ADMIN);

        openMaintenance(superAdmin);

        mockMvc.perform(get("/api/super-admin/settings").session(superAdmin)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/users").session(otherDevice)).andExpect(status().isOk());
    }
}
