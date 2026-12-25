package com.casfms;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import com.casfms.domain.FuelCalculation;
import com.casfms.domain.Mission;
import com.casfms.domain.WeatherSnapshot;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.UserRepository;
import com.casfms.repository.WeatherSnapshotRepository;

/**
 * Integration test: planlamacının hesap geçmişi (REQ-CALC-14). Kayıtlar doğrudan yazılır; yakıt ve mesafe
 * değerleri hesap sonucu değil, yalnızca yanıta taşındığı denetlenen örnek sayılardır.
 */
class CalculationHistoryIT extends ApiTestSupport {

    private static final String OTHER_PLANNER = "200002";
    private static final String URL = "/api/planner/calculations";

    @Autowired private MissionRepository missionRepository;
    @Autowired private FuelCalculationRepository calculationRepository;
    @Autowired private WeatherSnapshotRepository weatherSnapshotRepository;
    @Autowired private UserRepository userRepository;

    private Mission first;
    private Mission second;

    @BeforeEach
    void setUp() {
        calculationRepository.deleteAllInBatch(); // yerel veritabanındaki kayıtlar sayıları etkilemesin (geri alınır)
        first = mission(PLANNER, "Birinci Görev");
        second = mission(PLANNER, "İkinci Görev");
    }

    private Mission mission(String planner, String name) {
        Mission mission = new Mission();
        mission.setName(name);
        mission.setPlanner(userRepository.findByServiceNumber(planner).orElseThrow());
        return missionRepository.save(mission);
    }

    private FuelCalculation calculation(Mission mission, String calculatedAt, boolean feasible, boolean fallbackUsed) {
        WeatherSnapshot weather = new WeatherSnapshot();
        weather.setFetchedAt(LocalDateTime.parse(calculatedAt));
        weather.setFallbackUsed(fallbackUsed);
        weatherSnapshotRepository.save(weather);
        FuelCalculation calculation = new FuelCalculation();
        calculation.setMission(mission);
        calculation.setWeatherSnapshot(weather);
        calculation.setCalculatedAt(LocalDateTime.parse(calculatedAt));
        calculation.setFeasible(feasible);
        calculation.setRequiredFuelLb(4000.0);
        calculation.setRouteLengthNm(150.0);
        return calculationRepository.save(calculation);
    }

    private ResultActions list(String serviceNumber, String query) throws Exception {
        return mockMvc.perform(get(URL + query).session(sessionOf(serviceNumber)));
    }

    @Test
    @Tag("REQ-CALC-14")
    @DisplayName("REQ-CALC-14: Planlamacı yalnızca kendi görevlerinin hesaplarını, yeniden eskiye görür")
    void onlyOwnCalculations() throws Exception {
        FuelCalculation older = calculation(first, "2026-03-01T10:00:00", true, false);
        FuelCalculation newer = calculation(second, "2026-03-02T10:00:00", false, true);
        FuelCalculation foreign = calculation(mission(OTHER_PLANNER, "Başkasının Görevi"),
            "2026-03-03T10:00:00", true, false);

        list(PLANNER, "")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.items.length()").value(2))
            .andExpect(jsonPath("$.items[0].id").value(newer.getId()))
            .andExpect(jsonPath("$.items[0].missionId").value(second.getId()))
            .andExpect(jsonPath("$.items[0].missionName").value("İkinci Görev"))
            .andExpect(jsonPath("$.items[0].calculatedAt").value("2026-03-02T10:00:00"))
            .andExpect(jsonPath("$.items[0].feasible").value(false))
            .andExpect(jsonPath("$.items[0].requiredFuelLb").value(4000.0))
            .andExpect(jsonPath("$.items[0].routeLengthNm").value(150.0))
            .andExpect(jsonPath("$.items[0].fallbackUsed").value(true))
            .andExpect(jsonPath("$.items[1].id").value(older.getId()))
            .andExpect(jsonPath("$.items[1].fallbackUsed").value(false));
        list(OTHER_PLANNER, "")
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.items[0].id").value(foreign.getId()));
    }

    @Test
    @Tag("REQ-CALC-14")
    @DisplayName("REQ-CALC-14: feasible=false yalnızca UYGUN DEĞİL, feasible=true yalnızca UYGUN hesapları döner")
    void feasibleFilter() throws Exception {
        calculation(first, "2026-03-01T10:00:00", true, false);
        FuelCalculation infeasible = calculation(first, "2026-03-02T10:00:00", false, false);
        calculation(second, "2026-03-03T10:00:00", true, false);

        list(PLANNER, "?feasible=false")
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.items[0].id").value(infeasible.getId()));
        list(PLANNER, "?feasible=true")
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.items[?(@.feasible == false)]").isEmpty());
    }

    // Kayıtlar: 1 Mart 23:59:59 | 2 Mart 00:00:00 | 2 Mart 23:59:59 | 3 Mart 00:00:00 (günün ilk ve son anları)
    @ParameterizedTest(name = "{0} → {1} kayıt")
    @CsvSource({
        "?from=2026-03-02&to=2026-03-02, 2", // yalnızca 2 Mart'ın iki kaydı
        "?from=2026-03-02,               3", // 1 Mart dışındakiler
        "?to=2026-03-02,                 3", // 3 Mart dışındakiler
        "?from=2026-03-04,               0"
    })
    @Tag("REQ-CALC-14")
    @DisplayName("REQ-CALC-14: Tarih aralığının iki ucu da dahildir")
    void dateFilter(String query, int expected) throws Exception {
        calculation(first, "2026-03-01T23:59:59", true, false);
        calculation(first, "2026-03-02T00:00:00", true, false);
        calculation(first, "2026-03-02T23:59:59", true, false);
        calculation(first, "2026-03-03T00:00:00", true, false);

        list(PLANNER, query).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(expected));
    }

    @Test
    @Tag("REQ-CALC-14")
    @DisplayName("REQ-CALC-14: 25 hesap → ilk sayfada 20, ikinci sayfada 5 kayıt")
    void pages() throws Exception {
        for (int i = 1; i <= 25; i++) {
            calculation(first, "2026-03-%02dT10:00:00".formatted(i), true, false);
        }

        list(PLANNER, "?page=0")
            .andExpect(jsonPath("$.items.length()").value(20))
            .andExpect(jsonPath("$.items[0].calculatedAt").value("2026-03-25T10:00:00"))
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(20))
            .andExpect(jsonPath("$.totalElements").value(25))
            .andExpect(jsonPath("$.totalPages").value(2));
        list(PLANNER, "?page=1")
            .andExpect(jsonPath("$.items.length()").value(5))
            .andExpect(jsonPath("$.items[0].calculatedAt").value("2026-03-05T10:00:00"))
            .andExpect(jsonPath("$.items[4].calculatedAt").value("2026-03-01T10:00:00"));
    }

    @ParameterizedTest(name = "{0} → 400")
    @ValueSource(strings = {"?page=-1", "?size=101", "?feasible=belki", "?from=01.03.2026"})
    @Tag("REQ-CALC-14")
    @DisplayName("REQ-CALC-14: Geçersiz sayfa, boyut veya filtre → 400")
    void invalidParameters(String query) throws Exception {
        list(PLANNER, query).andExpect(status().isBadRequest());
    }

    @Test
    @Tag("REQ-CALC-14")
    @DisplayName("REQ-CALC-14: Bitiş tarihi başlangıçtan önceyse 400 ve alan mesajı")
    void reversedDateRange() throws Exception {
        list(PLANNER, "?from=2026-03-02&to=2026-03-01")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.to").value("Bitiş tarihi başlangıç tarihinden önce olamaz"));
    }

    @ParameterizedTest(name = "{0} → 403")
    @ValueSource(strings = {"900001", ADMIN, PILOT})
    @Tag("REQ-AUTH-05")
    @DisplayName("REQ-AUTH-05: Hesap geçmişi PLANNER dışındaki rollere kapalı")
    void otherRolesAreForbidden(String serviceNumber) throws Exception {
        list(serviceNumber, "").andExpect(status().isForbidden());
    }
}
