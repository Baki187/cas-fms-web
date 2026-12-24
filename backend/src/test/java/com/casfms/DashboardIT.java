package com.casfms;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.UserRepository;

/**
 * Integration test: panoların erişim kuralları ve seed verisiyle içerikleri (REQ-DASH-02).
 * Planlamacı ve pilot panosunun içeriği görev akışıyla birlikte MissionFlowApiIT'tedir.
 */
@Tag("REQ-DASH-02")
class DashboardIT extends ApiTestSupport {

    private static final String SUPER_ADMIN = "900001";

    @Autowired private UserRepository userRepository;
    @Autowired private HardpointRepository hardpointRepository;
    @Autowired private HardpointCompatibilityRepository compatibilityRepository;

    // 4 rol × 4 pano = 16 durum: yalnızca köşegen 200.
    // SUPER_ADMIN diğer /api/admin uçlarına erişir ama yönetici panosuna erişmez; kendi panosu vardır.
    @ParameterizedTest(name = "{0} → {1}: {2}")
    @CsvSource({
        "900001, super-admin, 200",
        "900001, admin,       403",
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
    @DisplayName("REQ-DASH-02: Her rol yalnızca kendi panosuna erişir")
    void accessMatrix(String serviceNumber, String dashboard, int expectedStatus) throws Exception {
        mockMvc.perform(get("/api/" + dashboard + "/dashboard").session(sessionOf(serviceNumber)))
            .andExpect(status().is(expectedStatus));
    }

    @Test
    @DisplayName("REQ-DASH-02: Oturumsuz pano isteği 401")
    void anonymousIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("REQ-DASH-02: Yönetici panosu sayıları başlangıç verisiyle aynı")
    void adminCountsMatchSeedData() throws Exception {
        // docs/seed-data.md:
        //   Uçak Tipleri: F-16C, F-16D, F-4E = 3
        //   Uçaklar: 91-0011, 91-0012, 92-0021, 92-0022, 77-0301, 77-0302 = 6
        //   Mühimmatlar tablosu = 8
        //   SAM Tehdit Tipleri: SA-6, SA-8, SA-11, SA-15 = 4
        //   İstasyon Uyumluluğu: 23 istasyonun hepsinde en az bir yük var → uyumsuz istasyon 0
        mockMvc.perform(get("/api/admin/dashboard").session(sessionOf(ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.aircraftTypeCount").value(3))
            .andExpect(jsonPath("$.aircraftCount").value(6))
            .andExpect(jsonPath("$.munitionCount").value(8))
            .andExpect(jsonPath("$.zoneTypeCount").value(4))
            .andExpect(jsonPath("$.stationsWithoutMunitionCount").value(0));
    }

    @Test
    @DisplayName("REQ-DASH-02: Uyumluluğu tamamen silinen istasyon panoda sayılır")
    void stationWithoutMunitionIsCounted() throws Exception {
        compatibilityRepository.deleteByHardpointId(hardpointRepository.findAll().get(0).getId());

        mockMvc.perform(get("/api/admin/dashboard").session(sessionOf(ADMIN)))
            .andExpect(jsonPath("$.stationsWithoutMunitionCount").value(1));
    }

    @Test
    @DisplayName("REQ-DASH-02: Süper yönetici panosu kullanıcı sayıları başlangıç verisiyle aynı")
    void superAdminUserCountsMatchSeedData() throws Exception {
        // docs/seed-data.md, Demo Kullanıcılar (7):
        //   SUPER_ADMIN: 900001 → 1 aktif
        //   ADMIN: 100001 → 1 aktif
        //   PLANNER: 200001, 200002 → 2 aktif
        //   PILOT: 300001, 300002 → 2 aktif; 300003 → 1 askıda
        mockMvc.perform(get("/api/super-admin/dashboard").session(sessionOf(SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.userCounts.length()").value(4))
            .andExpect(jsonPath("$.userCounts[0].role").value("SUPER_ADMIN"))
            .andExpect(jsonPath("$.userCounts[0].active").value(1))
            .andExpect(jsonPath("$.userCounts[0].suspended").value(0))
            .andExpect(jsonPath("$.userCounts[1].role").value("ADMIN"))
            .andExpect(jsonPath("$.userCounts[1].active").value(1))
            .andExpect(jsonPath("$.userCounts[1].suspended").value(0))
            .andExpect(jsonPath("$.userCounts[2].role").value("PLANNER"))
            .andExpect(jsonPath("$.userCounts[2].active").value(2))
            .andExpect(jsonPath("$.userCounts[2].suspended").value(0))
            .andExpect(jsonPath("$.userCounts[3].role").value("PILOT"))
            .andExpect(jsonPath("$.userCounts[3].active").value(2))
            .andExpect(jsonPath("$.userCounts[3].suspended").value(1))
            // Sistem Ayarları tablosu: ikisi de "false"
            .andExpect(jsonPath("$.maintenanceMode").value(false))
            .andExpect(jsonPath("$.announcementActive").value(false));
    }

    @Test
    @DisplayName("REQ-DASH-02: Panolardaki denetim kayıtları en fazla 10 ve role göre süzülür")
    void recentAuditLogsAreLimitedAndFiltered() throws Exception {
        MockHttpSession superAdmin = sessionOf(SUPER_ADMIN);
        long pilotId = userRepository.findByServiceNumber("300002").orElseThrow().getId();
        // Pilotla ilgili 11 kayıt (6 askıya alma, 5 etkinleştirme), ardından ADMIN'in göremeyeceği 1 ayar kaydı
        for (int i = 0; i < 11; i++) {
            send(superAdmin, patch("/api/admin/users/{id}/status", pilotId), """
                {"active": %s}""".formatted(i % 2 == 1)).andExpect(status().isOk());
        }
        send(superAdmin, put("/api/super-admin/settings/announcement_text"), """
            {"value": "Duyuru"}""").andExpect(status().isOk());

        mockMvc.perform(get("/api/super-admin/dashboard").session(superAdmin))
            .andExpect(jsonPath("$.recentAuditLogs.length()").value(10))
            .andExpect(jsonPath("$.recentAuditLogs[0].action").value("SETTING_CHANGED"));
        mockMvc.perform(get("/api/admin/dashboard").session(sessionOf(ADMIN)))
            .andExpect(jsonPath("$.recentAuditLogs.length()").value(10))
            .andExpect(jsonPath("$.recentAuditLogs[0].action").value("USER_SUSPENDED"));
    }
}
