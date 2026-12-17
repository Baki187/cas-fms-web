package com.casfms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import com.casfms.domain.Aircraft;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionStatus;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MunitionRepository;
import com.casfms.repository.ThreatTypeRepository;
import com.casfms.repository.UserRepository;

/**
 * Görev planlama API'si: gerçek PostgreSQL, seed verisi, tam güvenlik zinciri.
 * Her test @Transactional (ApiTestSupport) olduğu için geri alınır.
 */
class MissionApiIT extends ApiTestSupport {

    private static final String F16_TAIL = "91-0011";
    private static final String F16_TYPE = "F-16C Blok 50";

    @Autowired private AircraftRepository aircraftRepository;
    @Autowired private HardpointRepository hardpointRepository;
    @Autowired private MunitionRepository munitionRepository;
    @Autowired private ThreatTypeRepository threatTypeRepository;
    @Autowired private MissionRepository missionRepository;
    @Autowired private UserRepository userRepository;

    private Aircraft aircraft(String tail) {
        return aircraftRepository.findAll().stream()
            .filter(a -> a.getTailNumber().equals(tail))
            .findFirst().orElseThrow();
    }

    private long stationId(long aircraftTypeId, int stationNo) {
        return hardpointRepository.findByAircraftTypeIdOrderByStationNo(aircraftTypeId).stream()
            .filter(h -> h.getStationNo() == stationNo)
            .findFirst().orElseThrow().getId();
    }

    private long munitionId(String name) {
        return munitionRepository.findAll().stream()
            .filter(m -> m.getName().equals(name))
            .findFirst().orElseThrow().getId();
    }

    private long threatTypeId(String name) {
        return threatTypeRepository.findAll().stream()
            .filter(t -> t.getName().equals(name))
            .findFirst().orElseThrow().getId();
    }

    private long createMission(MockHttpSession planner, String name) throws Exception {
        return idOf(send(planner, post("/api/planner/missions"), """
            {"name": "%s", "loiterMinutes": 15}""".formatted(name)));
    }

    private void assignF16(MockHttpSession planner, long missionId) throws Exception {
        send(planner, put("/api/planner/missions/{id}", missionId), """
            {"name": "Görev", "aircraftId": %d, "pilotId": null, "loiterMinutes": 15}"""
            .formatted(aircraft(F16_TAIL).getId()))
            .andExpect(status().isOk());
    }

    private String text(ResultActions result, String field) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString()).get(field).asText();
    }

    @Test
    @Tag("REQ-MSN-01")
    @DisplayName("REQ-MSN-01: 200001 görev oluşturur → 201, DRAFT, listede görünür")
    void plannerCreatesDraftMissionVisibleInList() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);

        send(planner, post("/api/planner/missions"), """
            {"name": "Görev Alfa", "loiterMinutes": 10}""")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andExpect(jsonPath("$.plannerName").value("Planlama Subayı Bir"));

        send(planner, get("/api/planner/missions"), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("Görev Alfa"))
            .andExpect(jsonPath("$[0].status").value("DRAFT"));
    }

    @Test
    @Tag("REQ-MSN-01")
    @DisplayName("REQ-MSN-01: Bekleme süresi 241 → 400 ve fieldErrors")
    void loiterOutOfRangeIsValidationError() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);

        send(planner, post("/api/planner/missions"), """
            {"name": "Görev", "loiterMinutes": 241}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.loiterMinutes").exists());
    }

    @Test
    @Tag("REQ-MSN-02")
    @Tag("REQ-MSN-03")
    @DisplayName("REQ-MSN-02, REQ-MSN-03: F-16C (91-0011) atanır; uyumlu istasyon → 200, uyumsuz → 422 ve istasyon no")
    void aircraftAssignmentAndLoadoutRules() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = createMission(planner, "Görev Beta");
        Aircraft f16 = aircraft(F16_TAIL);
        long typeId = f16.getAircraftType().getId();

        send(planner, put("/api/planner/missions/{id}", missionId), """
            {"name": "Görev Beta", "aircraftId": %d, "pilotId": null, "loiterMinutes": 15}""".formatted(f16.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.aircraft.tailNumber").value(F16_TAIL))
            .andExpect(jsonPath("$.aircraft.aircraftTypeName").value(F16_TYPE));

        // İstasyon 3, Mk-82 seed'de uyumludur ve 500 lb ≤ 3500 lb
        send(planner, put("/api/planner/missions/{id}/loadout", missionId), """
            {"items": [{"hardpointId": %d, "munitionId": %d}]}""".formatted(
                stationId(typeId, 3), munitionId("Mk-82")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.loadouts[0].stationNo").value(3))
            .andExpect(jsonPath("$.loadouts[0].munitionName").value("Mk-82"));

        // İstasyon 1 yalnızca AIM-9 takar → uyumsuz
        send(planner, put("/api/planner/missions/{id}/loadout", missionId), """
            {"items": [{"hardpointId": %d, "munitionId": %d}]}""".formatted(
                stationId(typeId, 1), munitionId("Mk-82")))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.message").value("İstasyon 1: uyumsuz yük"));

        // Yükleme değişmedi: hâlâ yalnızca istasyon 3
        send(planner, get("/api/planner/missions/{id}", missionId), null)
            .andExpect(jsonPath("$.loadouts.length()").value(1));
    }

    @Test
    @Tag("REQ-MSN-03")
    @DisplayName("REQ-MSN-03: Aynı istasyon istekte iki kez → 400")
    void duplicateStationInRequestIsRejected() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = createMission(planner, "Görev Gama");
        assignF16(planner, missionId);
        long station = stationId(aircraft(F16_TAIL).getAircraftType().getId(), 3);
        long mk82 = munitionId("Mk-82");

        send(planner, put("/api/planner/missions/{id}/loadout", missionId), """
            {"items": [{"hardpointId": %d, "munitionId": %d}, {"hardpointId": %d, "munitionId": %d}]}"""
            .formatted(station, mk82, station, mk82))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.items").exists());
    }

    @Test
    @Tag("REQ-MSN-04")
    @Tag("REQ-CALC-01")
    @Tag("REQ-CALC-02")
    @Tag("REQ-CALC-03")
    @DisplayName("REQ-MSN-04, REQ-CALC-01..03: F-16C önizleme → DI 16, brüt 27450 lb, yakıt akışı 3240 lb/saat")
    void previewMatchesCalcReferenceScenario() throws Exception {
        // Referans: taban akış 3000, boş 19000, iç yakıt 7000, MTOW 42000 (seed).
        // İstasyon 3 ve 7: Mk-82 (500 lb, DI 6) → DI 6 + 6 = 12
        // İstasyon 5: ASELPOD (450 lb, DI 4) → DI 4; toplam DI = 16
        // Brüt = 19000 + (500 + 500 + 450) + 7000 = 27450
        // Yakıt akışı = 3000 × (1 + 16 × 0,005) = 3000 × 1,08 = 3240
        MockHttpSession planner = sessionOf(PLANNER);
        long typeId = aircraft(F16_TAIL).getAircraftType().getId();
        long missionsBefore = missionRepository.count();

        send(planner, post("/api/planner/loadout/preview"), """
            {"aircraftTypeId": %d, "items": [
              {"hardpointId": %d, "munitionId": %d},
              {"hardpointId": %d, "munitionId": %d},
              {"hardpointId": %d, "munitionId": %d}]}""".formatted(
                typeId,
                stationId(typeId, 3), munitionId("Mk-82"),
                stationId(typeId, 7), munitionId("Mk-82"),
                stationId(typeId, 5), munitionId("ASELPOD Hedefleme Podu")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalDragIndex").value(16.0))
            .andExpect(jsonPath("$.grossWeightLb").value(27450.0))
            .andExpect(jsonPath("$.fuelFlowLbPerHr").value(closeTo(3240.0, 0.01)))
            .andExpect(jsonPath("$.warnings").isEmpty());

        // Önizleme kaydetmez (REQ-MSN-04): görev sayısı değişmez
        assertThat(missionRepository.count()).isEqualTo(missionsBefore);
    }

    @Test
    @Tag("REQ-MSN-05")
    @DisplayName("REQ-MSN-05: BASE–IP–TARGET–BASE rotası sıralı döner; ilk nokta BASE değilse 422")
    void routeIsStoredInOrderAndValidated() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = createMission(planner, "Görev Delta");

        send(planner, put("/api/planner/missions/{id}/waypoints", missionId), """
            {"points": [
              {"type": "BASE", "latitude": 38.4353, "longitude": 38.0909},
              {"type": "IP", "latitude": 38.0, "longitude": 39.0},
              {"type": "TARGET", "latitude": 37.894, "longitude": 40.201},
              {"type": "BASE", "latitude": 38.4353, "longitude": 38.0909}]}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.waypoints[0].type").value("BASE"))
            .andExpect(jsonPath("$.waypoints[1].type").value("IP"))
            .andExpect(jsonPath("$.waypoints[2].type").value("TARGET"))
            .andExpect(jsonPath("$.waypoints[3].sequenceNo").value(4));

        send(planner, put("/api/planner/missions/{id}/waypoints", missionId), """
            {"points": [
              {"type": "IP", "latitude": 38.0, "longitude": 39.0},
              {"type": "TARGET", "latitude": 37.894, "longitude": 40.201},
              {"type": "BASE", "latitude": 38.4353, "longitude": 38.0909}]}""")
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.message").value("İlk rota noktası üs (BASE) olmalıdır"));
    }

    @Test
    @Tag("REQ-MSN-05")
    @DisplayName("REQ-MSN-05: Enlem 90.0001 → 400 ve fieldErrors")
    void coordinateOutOfRangeIsValidationError() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = createMission(planner, "Görev Epsilon");

        send(planner, put("/api/planner/missions/{id}/waypoints", missionId), """
            {"points": [
              {"type": "BASE", "latitude": 90.0001, "longitude": 38.0},
              {"type": "BASE", "latitude": 38.0, "longitude": 39.0}]}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors['points[0].latitude']").exists());
    }

    @Test
    @Tag("REQ-MSN-06")
    @DisplayName("REQ-MSN-06: SAM tehdit konumu kaydedilir; olmayan tehdit tipi → 404")
    void threatSitesAreStoredAndTypeChecked() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = createMission(planner, "Görev Zeta");

        send(planner, put("/api/planner/missions/{id}/threat-sites", missionId), """
            {"sites": [{"threatTypeId": %d, "latitude": 38.0, "longitude": 39.0}]}""".formatted(
                threatTypeId("SA-6")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.threatSites[0].threatTypeName").value("SA-6"))
            .andExpect(jsonPath("$.threatSites[0].engagementRadiusNm").value(13.0));

        send(planner, put("/api/planner/missions/{id}/threat-sites", missionId), """
            {"sites": [{"threatTypeId": 999999, "latitude": 38.0, "longitude": 39.0}]}""")
            .andExpect(status().isNotFound());
    }

    @Test
    @Tag("REQ-MSN-02")
    @DisplayName("REQ-MSN-02: Askıdaki pilot (300003) ve planlayıcı pilot olarak atanamaz → 422")
    void invalidPilotAssignmentIsRejected() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = createMission(planner, "Görev Eta");
        long suspendedPilot = pilotIdOf("300003");

        send(planner, put("/api/planner/missions/{id}", missionId), """
            {"name": "Görev Eta", "aircraftId": null, "pilotId": %d, "loiterMinutes": 15}""".formatted(suspendedPilot))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.message").value("Seçilen kullanıcı aktif bir pilot değil"));
    }

    @Test
    @Tag("REQ-MSN-03")
    @Tag("REQ-MSN-05")
    @Tag("REQ-MSN-06")
    @DisplayName("REQ-MSN-03, 05, 06: Listede null eleman → 400 (500 değil)")
    void nullListElementIsValidationError() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = createMission(planner, "Görev Mu");
        assignF16(planner, missionId);

        send(planner, put("/api/planner/missions/{id}/loadout", missionId), """
            {"items": [null]}""").andExpect(status().isBadRequest());
        send(planner, put("/api/planner/missions/{id}/waypoints", missionId), """
            {"points": [null, null]}""").andExpect(status().isBadRequest());
        send(planner, put("/api/planner/missions/{id}/threat-sites", missionId), """
            {"sites": [null]}""").andExpect(status().isBadRequest());
        send(planner, post("/api/planner/loadout/preview"), """
            {"aircraftTypeId": %d, "items": [null]}""".formatted(aircraft(F16_TAIL).getAircraftType().getId()))
            .andExpect(status().isBadRequest());
    }

    @Test
    @Tag("REQ-MSN-01")
    @DisplayName("REQ-MSN-01: Başka planlamacının görevine erişim → 403 ve Türkçe mesaj")
    void otherPlannerIsForbidden() throws Exception {
        long missionId = createMission(sessionOf(PLANNER), "Görev Theta");
        MockHttpSession otherPlanner = sessionOf("200002");

        send(otherPlanner, get("/api/planner/missions/{id}", missionId), null)
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("Bu göreve erişim yetkiniz yok"));
        send(otherPlanner, delete("/api/planner/missions/{id}", missionId), null)
            .andExpect(status().isForbidden());
    }

    @Test
    @Tag("REQ-AUTH-03")
    @DisplayName("REQ-AUTH-03: PILOT rolü /api/planner/** uçlarına erişemez → 403")
    void pilotCannotUsePlannerApi() throws Exception {
        MockHttpSession pilot = sessionOf(PILOT);

        send(pilot, get("/api/planner/missions"), null).andExpect(status().isForbidden());
        send(pilot, post("/api/planner/loadout/preview"), """
            {"aircraftTypeId": 1, "items": []}""").andExpect(status().isForbidden());
    }

    @Test
    @Tag("REQ-FLOW-04")
    @DisplayName("REQ-FLOW-04: APPROVED görev güncellenemez, silinemez ve yüklenemez → 422")
    void approvedMissionIsReadOnly() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = createMission(planner, "Görev Iota");
        Mission mission = missionRepository.findById(missionId).orElseThrow();
        mission.setStatus(MissionStatus.APPROVED);
        missionRepository.saveAndFlush(mission);

        String message = "İncelemedeki veya onaylanmış görev değiştirilemez";
        send(planner, put("/api/planner/missions/{id}", missionId), """
            {"name": "Yeni ad", "aircraftId": null, "pilotId": null, "loiterMinutes": 0}""")
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.message").value(message));
        send(planner, delete("/api/planner/missions/{id}", missionId), null)
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.message").value(message));
        send(planner, put("/api/planner/missions/{id}/loadout", missionId), """
            {"items": []}""")
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @Tag("REQ-MSN-01")
    @DisplayName("REQ-MSN-01: Alt kaynak değişince görevin updatedAt değeri ilerler")
    void subResourceChangeAdvancesUpdatedAt() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        ResultActions created = send(planner, post("/api/planner/missions"), """
            {"name": "Görev Kappa", "loiterMinutes": 0}""").andExpect(status().isCreated());
        long missionId = idOf(created);
        LocalDateTime before = LocalDateTime.parse(text(created, "updatedAt"));

        Thread.sleep(20); // zaman çözünürlüğü için küçük bekleme
        ResultActions changed = send(planner, put("/api/planner/missions/{id}/threat-sites", missionId), """
            {"sites": [{"threatTypeId": %d, "latitude": 38.0, "longitude": 39.0}]}""".formatted(
                threatTypeId("SA-8")))
            .andExpect(status().isOk());

        assertThat(LocalDateTime.parse(text(changed, "updatedAt"))).isAfter(before);
    }

    @Test
    @Tag("REQ-MSN-01")
    @DisplayName("REQ-MSN-01: Taslak görev silinir → 204; sonra detay 404")
    void draftMissionCanBeDeleted() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = createMission(planner, "Görev Lambda");

        send(planner, delete("/api/planner/missions/{id}", missionId), null)
            .andExpect(status().isNoContent());
        send(planner, get("/api/planner/missions/{id}", missionId), null)
            .andExpect(status().isNotFound());
    }

    /** Kullanıcının kimliği (Long); API'de pilotId olarak kullanılır. */
    private long pilotIdOf(String serviceNumber) {
        return userRepository.findByServiceNumber(serviceNumber).orElseThrow().getId();
    }
}
