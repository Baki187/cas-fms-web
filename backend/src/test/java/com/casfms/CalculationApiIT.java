package com.casfms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import com.casfms.domain.Aircraft;
import com.casfms.domain.FuelCalculation;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MunitionRepository;
import com.casfms.repository.ThreatTypeRepository;
import com.casfms.weather.WeatherClient;
import com.casfms.weather.WeatherData;
import com.casfms.weather.WeatherUnavailableException;
import com.fasterxml.jackson.databind.JsonNode;

import jakarta.persistence.EntityManager;

/**
 * "Hesapla" uç noktası uçtan uca: gerçek PostgreSQL, seed verisi, taklit hava durumu servisi.
 * Her test @Transactional (ApiTestSupport) olduğu için geri alınır.
 */
class CalculationApiIT extends ApiTestSupport {

    private static final double TOLERANCE = 0.01;

    // Rota: BASE LTAT → IP → TARGET → BASE LTAT. IP ve TARGET kurgusal koordinatlardır.
    private static final String ROUTE = """
        {"points": [
          {"type": "BASE", "latitude": 38.4353, "longitude": 38.0909},
          {"type": "IP", "latitude": 38.2, "longitude": 38.8},
          {"type": "TARGET", "latitude": 38.0, "longitude": 39.5},
          {"type": "BASE", "latitude": 38.4353, "longitude": 38.0909}]}""";

    @MockitoBean private WeatherClient weatherClient;

    @Autowired private AircraftRepository aircraftRepository;
    @Autowired private HardpointRepository hardpointRepository;
    @Autowired private MunitionRepository munitionRepository;
    @Autowired private ThreatTypeRepository threatTypeRepository;
    @Autowired private FuelCalculationRepository calculationRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManager entityManager;

    private Aircraft f16() {
        return aircraftRepository.findAll().stream()
            .filter(a -> a.getTailNumber().equals("91-0011")).findFirst().orElseThrow();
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

    /**
     * 2A referans senaryosunun görevi: F-16C (91-0011), istasyon 3 ve 7'ye Mk-82 (500 lb, DI 6),
     * istasyon 5'e ASELPOD (450 lb, DI 4), 15 dk bekleme, kısıtlı bölge yok.
     */
    private long referenceMission(MockHttpSession planner) throws Exception {
        long id = idOf(send(planner, post("/api/planner/missions"), """
            {"name": "Hesap Görevi", "loiterMinutes": 15}"""));
        send(planner, put("/api/planner/missions/{id}", id), """
            {"name": "Hesap Görevi", "aircraftId": %d, "pilotId": null, "loiterMinutes": 15}"""
            .formatted(f16().getId())).andExpect(status().isOk());
        send(planner, put("/api/planner/missions/{id}/loadout", id), """
            {"items": [{"hardpointId": %d, "munitionId": %d},
                       {"hardpointId": %d, "munitionId": %d},
                       {"hardpointId": %d, "munitionId": %d}]}""".formatted(
                stationId(3), munitionId("Mk-82"),
                stationId(7), munitionId("Mk-82"),
                stationId(5), munitionId("ASELPOD Hedefleme Podu"))).andExpect(status().isOk());
        send(planner, put("/api/planner/missions/{id}/waypoints", id), ROUTE).andExpect(status().isOk());
        return id;
    }

    @Test
    @Tag("REQ-CALC-11")
    @Tag("REQ-CALC-12")
    @Tag("REQ-WX-02")
    @Tag("REQ-ROUTE-04")
    @DisplayName("REQ-CALC-11, 12, REQ-WX-02, REQ-ROUTE-04: Uçtan uca hesap, kayıt ve son hesap")
    void endToEndCalculation() throws Exception {
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenReturn(new WeatherData(50, 90, 15, 1013.25));
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = referenceMission(planner);

        JsonNode r = json(send(planner, post("/api/planner/missions/{id}/calculate", missionId), null)
            .andExpect(status().isOk()));

        // Kesin beklenenler (oracle, 2A referans senaryosu):
        // DI = 6 + 6 + 4 = 16; brüt = 19000 + (500 + 500 + 450) + 7000 = 27450;
        // akış = 3000 × (1 + 16 × 0,005) = 3240; yer hızı = 450 − 50 = 400
        assertThat(r.get("totalDragIndex").asDouble()).isCloseTo(16, within(TOLERANCE));
        assertThat(r.get("grossWeightLb").asDouble()).isCloseTo(27450, within(TOLERANCE));
        assertThat(r.get("fuelFlowLbPerHr").asDouble()).isCloseTo(3240, within(TOLERANCE));
        assertThat(r.get("groundSpeedKt").asDouble()).isCloseTo(400, within(TOLERANCE));

        // Tutarlılık özellikleri (mesafeler haversine'den geldiği için kesin değer yerine):
        double routeLength = r.get("routeLengthNm").asDouble();
        double trip = r.get("tripFuelLb").asDouble();
        double reserve = r.get("reserveFuelLb").asDouble();
        double required = r.get("requiredFuelLb").asDouble();
        double bingo = r.get("bingoFuelLb").asDouble();
        double joker = r.get("jokerFuelLb").asDouble();
        assertThat(routeLength).isPositive();
        assertThat(trip).isCloseTo(routeLength / 400 * 3240 + 15.0 / 60 * 3240, within(TOLERANCE)); // REQ-CALC-06
        assertThat(reserve).isCloseTo(Math.max(0.10 * trip, 800), within(TOLERANCE));               // REQ-CALC-07
        assertThat(required).isCloseTo(trip + reserve, within(TOLERANCE));                           // REQ-CALC-08
        assertThat(joker).isCloseTo(bingo + 1000, within(TOLERANCE));                                // REQ-CALC-10
        assertThat(bingo).isLessThan(required);                                                       // REQ-CALC-09
        assertThat(r.get("feasible").asBoolean()).isTrue();
        assertThat(r.get("routeFailure").get("code").asText()).isEqualTo("NONE");
        assertThat(r.get("route")).hasSize(3);
        assertThat(r.get("fallbackUsed").asBoolean()).isFalse();

        // Veritabanına yazıldı (REQ-CALC-12, REQ-WX-02)
        FuelCalculation stored = calculationRepository.findById(r.get("id").asLong()).orElseThrow();
        assertThat(stored.getRequiredFuelLb()).isCloseTo(required, within(TOLERANCE));
        assertThat(stored.getRoutePathJson()).startsWith("[{\"from\":{\"lat\":38.4353,\"lon\":38.0909}");
        assertThat(stored.getWeatherSnapshot().getWindSpeedKt()).isEqualTo(50);
        assertThat(stored.getWeatherSnapshot().isFallbackUsed()).isFalse();

        // /calculations/latest aynı değerleri ve rotayı döner
        JsonNode latest = json(send(planner, get("/api/planner/missions/{id}/calculations/latest", missionId), null)
            .andExpect(status().isOk()));
        assertThat(latest).isEqualTo(r);

        // Geçmiş: ikinci hesap en üstte
        long secondId = json(send(planner, post("/api/planner/missions/{id}/calculate", missionId), null))
            .get("id").asLong();
        send(planner, get("/api/planner/missions/{id}/calculations", missionId), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].id").value(secondId));
    }

    @Test
    @Tag("REQ-WX-03")
    @DisplayName("REQ-WX-03: Hava durumu servisi hata verirse 200, standart atmosfer ve uyarı")
    void weatherFailureFallsBack() throws Exception {
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenThrow(new WeatherUnavailableException("kapalı"));
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = referenceMission(planner);

        send(planner, post("/api/planner/missions/{id}/calculate", missionId), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fallbackUsed").value(true))
            .andExpect(jsonPath("$.weather.windSpeedKt").value(0.0))
            .andExpect(jsonPath("$.groundSpeedKt").value(450.0))
            .andExpect(jsonPath("$.warnings[0]").value("Hava durumu alınamadı, standart atmosfer kullanıldı"));
    }

    @Test
    @Tag("REQ-ROUTE-02")
    @Tag("REQ-CALC-11")
    @DisplayName("REQ-ROUTE-02, REQ-CALC-11: Hedef kısıtlı bölgede → UYGUN DEĞİL, ROUTE_NOT_FOUND, POINT_IN_ZONE")
    void pointInZoneIsInfeasible() throws Exception {
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenReturn(new WeatherData(20, 90, 15, 1013.25));
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = referenceMission(planner);
        long sa6 = threatTypeRepository.findAll().stream()
            .filter(t -> t.getName().equals("SA-6")).findFirst().orElseThrow().getId();
        send(planner, put("/api/planner/missions/{id}/threat-sites", missionId), """
            {"sites": [{"threatTypeId": %d, "latitude": 38.0, "longitude": 39.5}]}""".formatted(sa6))
            .andExpect(status().isOk());

        send(planner, post("/api/planner/missions/{id}/calculate", missionId), null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.feasible").value(false))
            .andExpect(jsonPath("$.reasons[?(@.code == 'ROUTE_NOT_FOUND')]").exists())
            .andExpect(jsonPath("$.routeFailure.code").value("POINT_IN_ZONE"))
            .andExpect(jsonPath("$.route.length()").value(3))
            .andExpect(jsonPath("$.route[0].path.length()").value(2));
    }

    @Test
    @Tag("REQ-CALC-12")
    @DisplayName("REQ-CALC-12: Hesap Mission.updatedAt'i değiştirmez; veritabanında updatedAt ≤ calculatedAt")
    void calculationDoesNotChangeMissionUpdatedAt() throws Exception {
        when(weatherClient.fetch(anyDouble(), anyDouble())).thenReturn(new WeatherData(20, 90, 15, 1013.25));
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = referenceMission(planner);
        entityManager.flush(); // bekleyen görev güncellemeleri veritabanına yazılsın
        LocalDateTime updatedBefore = missionUpdatedAt(missionId);

        long calcId = json(send(planner, post("/api/planner/missions/{id}/calculate", missionId), null)
            .andExpect(status().isOk())).get("id").asLong();
        entityManager.flush();

        LocalDateTime updatedAfter = missionUpdatedAt(missionId);
        LocalDateTime calculatedAt = jdbcTemplate.queryForObject(
            "SELECT calculated_at FROM fuel_calculation WHERE id = ?", Timestamp.class, calcId).toLocalDateTime();
        assertThat(updatedAfter).isEqualTo(updatedBefore);
        assertThat(updatedAfter).isBeforeOrEqualTo(calculatedAt);
    }

    private LocalDateTime missionUpdatedAt(long missionId) {
        return jdbcTemplate.queryForObject("SELECT updated_at FROM mission WHERE id = ?", Timestamp.class, missionId)
            .toLocalDateTime();
    }

    @Test
    @Tag("REQ-CALC-11")
    @DisplayName("Uçak atanmamış görev → 422 'Hesap için uçak ve geçerli rota gerekli'")
    void missingAircraftIs422() throws Exception {
        MockHttpSession planner = sessionOf(PLANNER);
        long missionId = idOf(send(planner, post("/api/planner/missions"), """
            {"name": "Eksik Görev", "loiterMinutes": 0}"""));

        send(planner, post("/api/planner/missions/{id}/calculate", missionId), null)
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.message").value("Hesap için uçak ve geçerli rota gerekli"));
        send(planner, get("/api/planner/missions/{id}/calculations/latest", missionId), null)
            .andExpect(status().isNotFound());
    }

    @Test
    @Tag("REQ-AUTH-03")
    @DisplayName("REQ-AUTH-03: PILOT /calculate → 403; başka planlamacı → 403")
    void calculateIsForbiddenForOthers() throws Exception {
        long missionId = referenceMission(sessionOf(PLANNER));

        send(sessionOf(PILOT), post("/api/planner/missions/{id}/calculate", missionId), null)
            .andExpect(status().isForbidden());
        send(sessionOf("200002"), post("/api/planner/missions/{id}/calculate", missionId), null)
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("Bu göreve erişim yetkiniz yok"));
    }
}
