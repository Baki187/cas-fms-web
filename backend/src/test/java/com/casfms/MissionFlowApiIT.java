package com.casfms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import com.casfms.domain.Aircraft;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MunitionRepository;
import com.casfms.repository.ThreatTypeRepository;
import com.casfms.repository.UserRepository;
import com.casfms.weather.WeatherClient;
import com.casfms.weather.WeatherData;
import com.fasterxml.jackson.databind.JsonNode;

import jakarta.persistence.EntityManager;

/**
 * Onay akışı uçtan uca (REQ-FLOW-01..04, REQ-NOTIF-01, REQ-KNEE-01): gönder → pilot inceler → onay/revizyon,
 * bildirimler ve uçuş kartı. Gerçek PostgreSQL + seed verisi; hava durumu taklit. Her test geri alınır.
 */
class MissionFlowApiIT extends ApiTestSupport {

    private static final String OTHER_PILOT = "300002";
    private static final String OTHER_PLANNER = "200002";

    // CalculationApiIT ile aynı rota: BASE LTAT → IP → TARGET → BASE LTAT
    private static final String ROUTE = route(38.8);

    /** Rota; IP noktasının boylamı değiştirilebilir (adım 5: "bir rota noktasını değiştirir"). */
    private static String route(double ipLongitude) {
        return """
            {"points": [
              {"type": "BASE", "latitude": 38.4353, "longitude": 38.0909},
              {"type": "IP", "latitude": 38.2, "longitude": %s},
              {"type": "TARGET", "latitude": 38.0, "longitude": 39.5},
              {"type": "BASE", "latitude": 38.4353, "longitude": 38.0909}]}""".formatted(ipLongitude);
    }

    @MockitoBean private WeatherClient weatherClient;

    @Autowired private AircraftRepository aircraftRepository;
    @Autowired private HardpointRepository hardpointRepository;
    @Autowired private MunitionRepository munitionRepository;
    @Autowired private ThreatTypeRepository threatTypeRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;

    private MockHttpSession planner;

    @BeforeEach
    void setUp() throws Exception {
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenReturn(new WeatherData(20, 90, 15, 1013.25));
        planner = sessionOf(PLANNER);
    }

    // --- yardımcılar ---

    private Aircraft f16() {
        return aircraftRepository.findAll().stream()
            .filter(a -> a.getTailNumber().equals("91-0011")).findFirst().orElseThrow();
    }

    private long pilotId(String serviceNumber) {
        return userRepository.findByServiceNumber(serviceNumber).orElseThrow().getId();
    }

    private long stationId(int stationNo) {
        return hardpointRepository.findByAircraftTypeIdOrderByStationNo(f16().getAircraftType().getId()).stream()
            .filter(h -> h.getStationNo() == stationNo).findFirst().orElseThrow().getId();
    }

    private long munitionId(String name) {
        return munitionRepository.findAll().stream()
            .filter(m -> m.getName().equals(name)).findFirst().orElseThrow().getId();
    }

    private JsonNode json(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private String missionJson(String name, Long pilotId) {
        return """
            {"name": "%s", "aircraftId": %d, "pilotId": %s, "loiterMinutes": 15}"""
            .formatted(name, f16().getId(), pilotId == null ? "null" : pilotId.toString());
    }

    /** Uçak + pilot 300001 + yükleme + rota; henüz hesaplanmamış DRAFT görev. */
    private long missionWithPilot(String name) throws Exception {
        long id = idOf(send(planner, post("/api/planner/missions"), missionJson(name, pilotId(PILOT)))
            .andExpect(status().isCreated()));
        send(planner, put("/api/planner/missions/{id}/loadout", id), """
            {"items": [{"hardpointId": %d, "munitionId": %d}]}""".formatted(stationId(3), munitionId("Mk-82")))
            .andExpect(status().isOk());
        send(planner, put("/api/planner/missions/{id}/waypoints", id), ROUTE).andExpect(status().isOk());
        return id;
    }

    private ResultActions calculate(long id) throws Exception {
        return send(planner, post("/api/planner/missions/{id}/calculate", id), null).andExpect(status().isOk());
    }

    private ResultActions submit(long id) throws Exception {
        return send(planner, post("/api/planner/missions/{id}/submit", id), null);
    }

    /** Hesaplanmış ve pilota gönderilmiş (PENDING_REVIEW) görev. */
    private long submittedMission(String name) throws Exception {
        long id = missionWithPilot(name);
        calculate(id).andExpect(jsonPath("$.feasible").value(true));
        submit(id).andExpect(status().isOk());
        return id;
    }

    private ResultActions review(MockHttpSession pilot, long id, String json) throws Exception {
        return send(pilot, post("/api/pilot/missions/{id}/review", id), json);
    }

    private LocalDateTime dbUpdatedAt(long missionId) {
        entityManager.flush();
        return jdbcTemplate.queryForObject("SELECT updated_at FROM mission WHERE id = ?", Timestamp.class, missionId)
            .toLocalDateTime();
    }

    private void expect422(ResultActions result, String message) throws Exception {
        result.andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.message").value(message));
    }

    private long unreadCount(MockHttpSession session) throws Exception {
        return json(mockMvc.perform(get("/api/notifications/unread-count").session(session))
            .andExpect(status().isOk())).get("count").asLong();
    }

    // --- Uçtan uca akış ---

    /**
     * Tek senaryo, adım adım. Örnek PDF üretmek için: -Dkneeboard.sample=../docs/ornek-ucus-karti.pdf
     * (yol, Failsafe'in çalışma klasörü olan backend/'e göredir). Özellik yoksa dosya yazılmaz.
     */
    @Test
    @Tag("REQ-FLOW-01")
    @Tag("REQ-FLOW-02")
    @Tag("REQ-FLOW-03")
    @Tag("REQ-FLOW-04")
    @Tag("REQ-NOTIF-01")
    @Tag("REQ-KNEE-01")
    @DisplayName("REQ-FLOW-01..04, REQ-NOTIF-01, REQ-KNEE-01: Gönder → revizyon → düzelt → yeniden gönder → onay → PDF")
    void endToEndFlow() throws Exception {
        // 1. Planlamacı görevi kurar, hesaplatır, gönderir → PENDING_REVIEW (REQ-FLOW-01)
        long id = missionWithPilot("Uçtan Uca Görev");
        calculate(id).andExpect(jsonPath("$.feasible").value(true));
        LocalDateTime updatedBefore = dbUpdatedAt(id);
        submit(id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING_REVIEW"));
        assertThat(dbUpdatedAt(id)).as("durum geçişi updatedAt'i değiştirmez").isEqualTo(updatedBefore);

        // 2. Pilot listede görür, 1 okunmamış bildirimi var, detayı açar (REQ-FLOW-02, REQ-NOTIF-01)
        MockHttpSession pilot = sessionOf(PILOT);
        mockMvc.perform(get("/api/pilot/missions").session(pilot))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(id))
            .andExpect(jsonPath("$[0].status").value("PENDING_REVIEW"));
        assertThat(unreadCount(pilot)).isEqualTo(1);
        mockMvc.perform(get("/api/notifications").session(pilot))
            .andExpect(jsonPath("$.items[0].message").value("Yeni görev: Uçtan Uca Görev"));
        mockMvc.perform(get("/api/pilot/missions/{id}", id).session(pilot))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mission.name").value("Uçtan Uca Görev"))
            .andExpect(jsonPath("$.mission.aircraft.tailNumber").value("91-0011"))
            .andExpect(jsonPath("$.mission.aircraft.aircraftTypeName").exists())
            .andExpect(jsonPath("$.mission.loadouts.length()").value(1))
            .andExpect(jsonPath("$.mission.waypoints.length()").value(4))
            .andExpect(jsonPath("$.mission.threatSites").isArray())
            .andExpect(jsonPath("$.latestCalculation.feasible").value(true))
            .andExpect(jsonPath("$.latestCalculation.bingoFuelLb").isNumber())
            .andExpect(jsonPath("$.latestCalculation.route.length()").value(3))
            .andExpect(jsonPath("$.latestCalculation.weather.windSpeedKt").value(20.0))
            .andExpect(jsonPath("$.latestCalculation.warnings").isArray())
            .andExpect(jsonPath("$.reviews").isEmpty());

        // 3. Kısa notla revizyon → 400; geçerli notla → REVISION_REQUESTED (REQ-FLOW-03)
        review(pilot, id, """
            {"decision": "REVISION", "note": "   kısa not   "}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.note").value("Revizyon gerekçesi en az 10 karakter olmalıdır"));
        review(pilot, id, """
            {"decision": "REVISION", "note": "IP noktası tehdide çok yakın"}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.decision").value("REVISION"));
        mockMvc.perform(get("/api/planner/missions/{id}", id).session(planner))
            .andExpect(jsonPath("$.status").value("REVISION_REQUESTED"));

        // 4. Planlamacının 1 okunmamış bildirimi var, metinde not geçer (REQ-NOTIF-01)
        assertThat(unreadCount(planner)).isEqualTo(1);
        mockMvc.perform(get("/api/notifications").session(planner))
            .andExpect(jsonPath("$.items[0].message").value("Revizyon talebi: Uçtan Uca Görev — IP noktası tehdide çok yakın"));
        mockMvc.perform(get("/api/planner/missions/{id}/reviews", id).session(planner))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].note").value("IP noktası tehdide çok yakın"));

        // 5. Rota noktasını değiştirir, yeniden hesaplamadan gönderir → 422 (REQ-FLOW-01 K5)
        send(planner, put("/api/planner/missions/{id}/waypoints", id), route(38.6)).andExpect(status().isOk());
        expect422(submit(id), "Görev son hesaptan sonra değişti, yeniden hesaplayın");

        // 6. Yeniden hesaplar, gönderir → PENDING_REVIEW
        calculate(id).andExpect(jsonPath("$.feasible").value(true));
        submit(id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING_REVIEW"));

        // 7. Pilot onaylar → APPROVED; uçuş kartı iner (REQ-FLOW-03, REQ-KNEE-01)
        review(pilot, id, """
            {"decision": "APPROVE"}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.decision").value("APPROVE"));
        mockMvc.perform(get("/api/notifications").session(planner))
            .andExpect(jsonPath("$.items[0].message").value("Görev onaylandı: Uçtan Uca Görev"));
        byte[] pdf = mockMvc.perform(get("/api/pilot/missions/{id}/kneeboard.pdf", id).session(pilot))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "application/pdf"))
            .andExpect(header().string("Content-Disposition", "attachment; filename=\"ucus-karti-" + id + ".pdf\""))
            .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        String samplePath = System.getProperty("kneeboard.sample");
        if (samplePath != null) {
            Files.write(Path.of(samplePath), pdf);
        }

        // 8. Onaylanmış görev güncellenemez ve silinemez → 422 (REQ-FLOW-04)
        send(planner, put("/api/planner/missions/{id}", id), missionJson("Yeni Ad", pilotId(PILOT)))
            .andExpect(status().isUnprocessableEntity());
        send(planner, delete("/api/planner/missions/{id}", id), null)
            .andExpect(status().isUnprocessableEntity());
    }

    // --- Ayrı testler ---

    @Test
    @Tag("REQ-FLOW-02")
    @DisplayName("REQ-FLOW-02: 300002, 300001'in görevine → 403; 300001'in DRAFT görevi listesinde görünmez")
    void pilotAccessAndDraftHidden() throws Exception {
        long submitted = submittedMission("Erişim Görevi");
        long draft = missionWithPilot("Erişim Taslağı");

        mockMvc.perform(get("/api/pilot/missions/{id}", submitted).session(sessionOf(OTHER_PILOT)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("Bu göreve erişim yetkiniz yok"));

        MockHttpSession pilot = sessionOf(PILOT);
        JsonNode list = json(mockMvc.perform(get("/api/pilot/missions").session(pilot)).andExpect(status().isOk()));
        assertThat(list.findValues("id").stream().map(JsonNode::asLong).toList())
            .contains(submitted).doesNotContain(draft);
        mockMvc.perform(get("/api/pilot/missions/{id}", draft).session(pilot)).andExpect(status().isNotFound());
    }

    @Test
    @Tag("REQ-KNEE-01")
    @DisplayName("REQ-KNEE-01: PENDING_REVIEW görev için uçuş kartı → 422; başka pilot → 403")
    void kneeboardForPendingReviewIs422() throws Exception {
        long id = submittedMission("PDF Yok Görevi");

        expect422(mockMvc.perform(get("/api/pilot/missions/{id}/kneeboard.pdf", id).session(sessionOf(PILOT))),
            "Uçuş kartı yalnızca onaylanmış görevler için üretilir");
        mockMvc.perform(get("/api/pilot/missions/{id}/kneeboard.pdf", id).session(sessionOf(OTHER_PILOT)))
            .andExpect(status().isForbidden());
    }

    @Test
    @Tag("REQ-FLOW-01")
    @DisplayName("REQ-FLOW-01: Hesabı UYGUN DEĞİL olan görev gönderilemez → 422")
    void infeasibleMissionCannotBeSubmitted() throws Exception {
        long id = missionWithPilot("UYGUN DEĞİL Görev");
        long sa6 = threatTypeRepository.findAll().stream()
            .filter(t -> t.getName().equals("SA-6")).findFirst().orElseThrow().getId();
        send(planner, put("/api/planner/missions/{id}/threat-sites", id), """
            {"sites": [{"threatTypeId": %d, "latitude": 38.0, "longitude": 39.5}]}""".formatted(sa6))
            .andExpect(status().isOk());
        calculate(id).andExpect(jsonPath("$.feasible").value(false));

        expect422(submit(id), "Son hesap UYGUN DEĞİL, görev gönderilemez");
    }

    @Test
    @Tag("REQ-NOTIF-01")
    @DisplayName("REQ-NOTIF-01: Başkasının bildirimini okundu yapma → 403")
    void markingOthersNotificationIs403() throws Exception {
        submittedMission("Bildirim Görevi");
        long notificationId = json(mockMvc.perform(get("/api/notifications").session(sessionOf(PILOT))))
            .get("items").get(0).get("id").asLong();

        send(sessionOf(OTHER_PILOT), patch("/api/notifications/{id}/read", notificationId), null)
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("Bu bildirime erişim yetkiniz yok"));
    }

    // --- Ek kontroller ---

    @Test
    @Tag("REQ-FLOW-01")
    @DisplayName("REQ-FLOW-01: Revizyondan sonra görev düzenlenmeden aynı hesapla yeniden gönderilebilir (updatedAt kuralı)")
    void resubmitAfterRevisionWithoutEdit() throws Exception {
        long id = submittedMission("Yeniden Gönderim");
        review(sessionOf(PILOT), id, """
            {"decision": "REVISION", "note": "Joker yakıtı düşük kaldı"}""").andExpect(status().isOk());

        submit(id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING_REVIEW"));
    }

    @Test
    @Tag("REQ-FLOW-01")
    @DisplayName("REQ-FLOW-01: Görev kaydedildikten sonra saat geri giderse, yeni hesaplanan görev yine gönderilebilir")
    void clockMovedBackBeforeCalculation() throws Exception {
        long id = missionWithPilot("Saat Geri Görevi 1");
        // Son değişiklik "gelecekte": saat, kayıttan sonra 1 saat geri alınmış gibi
        shiftOneHourAhead("UPDATE mission SET updated_at = updated_at + INTERVAL '1 hour' WHERE id = ?", id);

        calculate(id).andExpect(jsonPath("$.feasible").value(true));

        submit(id).andExpect(status().isOk());
    }

    @Test
    @Tag("REQ-FLOW-01")
    @DisplayName("REQ-FLOW-01: Hesaptan sonra saat geri giderse, sonradan değişen görev yine gönderilemez (422)")
    void clockMovedBackBeforeEdit() throws Exception {
        long id = missionWithPilot("Saat Geri Görevi 2");
        calculate(id).andExpect(jsonPath("$.feasible").value(true));
        shiftOneHourAhead("UPDATE fuel_calculation SET calculated_at = calculated_at + INTERVAL '1 hour' WHERE mission_id = ?", id);

        send(planner, put("/api/planner/missions/{id}/waypoints", id), ROUTE).andExpect(status().isOk());

        expect422(submit(id), "Görev son hesaptan sonra değişti, yeniden hesaplayın");
    }

    private void shiftOneHourAhead(String sql, long missionId) {
        entityManager.flush(); // bekleyen değişiklikler clear() ile kaybolmasın
        jdbcTemplate.update(sql, missionId);
        entityManager.clear(); // görev, uygulamadaki gibi veritabanından yeniden okunsun
    }

    @Test
    @Tag("REQ-FLOW-01")
    @DisplayName("REQ-FLOW-01: K1 (incelemedeki görev), K2 (pilot yok / askıda), K3 (hesap yok) → 422")
    void submitPreconditions() throws Exception {
        long pending = submittedMission("K1 Görevi");
        expect422(submit(pending), "Görev bu durumda gönderilemez");

        long noPilot = idOf(send(planner, post("/api/planner/missions"), missionJson("K2 Görevi", null)));
        expect422(submit(noPilot), "Göreve aktif bir pilot atanmalı");

        long notCalculated = missionWithPilot("K3 Görevi");
        expect422(submit(notCalculated), "Görev henüz hesaplanmadı");

        calculate(notCalculated);
        entityManager.flush(); // bekleyen değişiklikler clear() ile kaybolmasın
        jdbcTemplate.update("UPDATE app_user SET active = FALSE WHERE service_number = ?", PILOT);
        entityManager.clear(); // pilot kaydı veritabanından yeniden okunsun
        expect422(submit(notCalculated), "Göreve aktif bir pilot atanmalı");
    }

    @Test
    @Tag("REQ-FLOW-01")
    @Tag("REQ-FLOW-02")
    @DisplayName("REQ-FLOW-01, 02: Başka planlamacı gönderemez → 403; pilot API'si planlamacıya kapalı → 403")
    void roleAndOwnershipRules() throws Exception {
        long id = missionWithPilot("Yabancı Görev");
        send(sessionOf(OTHER_PLANNER), post("/api/planner/missions/{id}/submit", id), null)
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/pilot/missions").session(planner)).andExpect(status().isForbidden());
    }

    @Test
    @Tag("REQ-FLOW-03")
    @DisplayName("REQ-FLOW-03: İncelemede olmayan görev için karar → 422")
    void reviewNotPendingIs422() throws Exception {
        long id = submittedMission("Çift Karar Görevi");
        MockHttpSession pilot = sessionOf(PILOT);
        review(pilot, id, """
            {"decision": "APPROVE"}""").andExpect(status().isOk());

        expect422(review(pilot, id, """
            {"decision": "APPROVE"}"""), "Bu görev incelemede değil");
    }

    @Test
    @Tag("REQ-DASH-02")
    @DisplayName("REQ-DASH-02: Planlamacı ve pilot panosu görev akışını izler: gönder → revizyon → onay")
    void dashboardsFollowMissionFlow() throws Exception {
        long approved = submittedMission("Onaylanacak");
        long revised = submittedMission("Düzeltilecek");
        MockHttpSession pilot = sessionOf(PILOT);

        // İkisi de incelemede: pilotta 2 bekleyen, onaylanan yok; planlamacıda 2 İncelemede
        mockMvc.perform(get("/api/pilot/dashboard").session(pilot))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pendingCount").value(2))
            .andExpect(jsonPath("$.pendingMissions[0].name").value("Düzeltilecek")) // en yeni önce
            .andExpect(jsonPath("$.approvedCount").value(0))
            .andExpect(jsonPath("$.lastApproved").isEmpty());

        review(pilot, approved, """
            {"decision": "APPROVE"}""").andExpect(status().isOk());
        review(pilot, revised, """
            {"decision": "REVISION", "note": "Rota yeniden çizilmeli"}""").andExpect(status().isOk());

        // BINGO ve JOKER, pilotun görev ekranındaki son hesapla aynı olmalı
        JsonNode calc = json(mockMvc.perform(get("/api/pilot/missions/{id}", approved).session(pilot)))
            .get("latestCalculation");
        mockMvc.perform(get("/api/pilot/dashboard").session(pilot))
            .andExpect(jsonPath("$.pendingCount").value(0))
            .andExpect(jsonPath("$.approvedCount").value(1))
            .andExpect(jsonPath("$.lastApproved.id").value(approved))
            .andExpect(jsonPath("$.lastApproved.name").value("Onaylanacak"))
            .andExpect(jsonPath("$.lastApproved.bingoFuelLb").value(calc.get("bingoFuelLb").asDouble()))
            .andExpect(jsonPath("$.lastApproved.jokerFuelLb").value(calc.get("jokerFuelLb").asDouble()));
        mockMvc.perform(get("/api/planner/dashboard").session(planner))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.statusCounts.DRAFT").value(0))
            .andExpect(jsonPath("$.statusCounts.PENDING_REVIEW").value(0))
            .andExpect(jsonPath("$.statusCounts.APPROVED").value(1))
            .andExpect(jsonPath("$.statusCounts.REVISION_REQUESTED").value(1))
            .andExpect(jsonPath("$.revisionMissions.length()").value(1))
            .andExpect(jsonPath("$.revisionMissions[0].id").value(revised))
            .andExpect(jsonPath("$.revisionMissions[0].note").value("Rota yeniden çizilmeli"))
            .andExpect(jsonPath("$.recentCalculations.length()").value(2))
            .andExpect(jsonPath("$.recentCalculations[0].missionName").value("Düzeltilecek"))
            .andExpect(jsonPath("$.recentCalculations[0].feasible").value(true));

        // Başka kullanıcılar bu görevleri kendi panolarında görmez
        mockMvc.perform(get("/api/planner/dashboard").session(sessionOf(OTHER_PLANNER)))
            .andExpect(jsonPath("$.statusCounts.APPROVED").value(0))
            .andExpect(jsonPath("$.recentCalculations").isEmpty());
        mockMvc.perform(get("/api/pilot/dashboard").session(sessionOf(OTHER_PILOT)))
            .andExpect(jsonPath("$.approvedCount").value(0));
    }

    @Test
    @Tag("REQ-NOTIF-01")
    @DisplayName("REQ-NOTIF-01: Tekini ve hepsini okundu yap; olmayan bildirim 404; oturumsuz 401")
    void notificationReadFlow() throws Exception {
        submittedMission("Bildirim Bir");
        submittedMission("Bildirim İki");
        MockHttpSession pilot = sessionOf(PILOT);
        assertThat(unreadCount(pilot)).isEqualTo(2);

        JsonNode list = json(mockMvc.perform(get("/api/notifications").session(pilot))).get("items");
        assertThat(list.get(0).get("message").asText()).isEqualTo("Yeni görev: Bildirim İki"); // en yeni önce
        send(pilot, patch("/api/notifications/{id}/read", list.get(0).get("id").asLong()), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.read").value(true));
        assertThat(unreadCount(pilot)).isEqualTo(1);

        send(pilot, patch("/api/notifications/read-all"), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.count").value(0));
        assertThat(unreadCount(pilot)).isZero();

        send(pilot, patch("/api/notifications/{id}/read", 999_999), null).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }
}
