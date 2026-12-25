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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import com.casfms.domain.FuelCalculation;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionReview;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.ReviewDecision;
import com.casfms.domain.WeatherSnapshot;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MissionReviewRepository;
import com.casfms.repository.UserRepository;
import com.casfms.repository.WeatherSnapshotRepository;

/**
 * Integration test: pilotun uçuş kartları listesi (REQ-KNEE-02). Kayıtlar doğrudan yazılır; bingo ve joker
 * değerleri hesap sonucu değil, son hesaptan alındığı denetlenen örnek sayılardır.
 */
class KneeboardListIT extends ApiTestSupport {

    private static final String OTHER_PILOT = "300002";
    private static final String URL = "/api/pilot/kneeboards";

    @Autowired private MissionRepository missionRepository;
    @Autowired private MissionReviewRepository reviewRepository;
    @Autowired private FuelCalculationRepository calculationRepository;
    @Autowired private WeatherSnapshotRepository weatherSnapshotRepository;
    @Autowired private AircraftRepository aircraftRepository;
    @Autowired private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        missionRepository.deleteAllInBatch(); // yerel veritabanındaki kayıtlar listeyi etkilemesin (geri alınır)
    }

    private Mission mission(String name, String pilot, MissionStatus status) {
        Mission mission = new Mission();
        mission.setName(name);
        mission.setPlanner(userRepository.findByServiceNumber(PLANNER).orElseThrow());
        mission.setPilot(userRepository.findByServiceNumber(pilot).orElseThrow());
        mission.setAircraft(aircraftRepository.findAll().stream()
            .filter(a -> a.getTailNumber().equals("91-0011")).findFirst().orElseThrow());
        mission.setStatus(status);
        return missionRepository.save(mission);
    }

    private void approve(Mission mission) {
        MissionReview review = new MissionReview();
        review.setMission(mission);
        review.setPilot(mission.getPilot());
        review.setDecision(ReviewDecision.APPROVE);
        reviewRepository.save(review);
    }

    private void calculation(Mission mission, String calculatedAt, double bingo, double joker) {
        WeatherSnapshot weather = new WeatherSnapshot();
        weather.setFetchedAt(LocalDateTime.parse(calculatedAt));
        weatherSnapshotRepository.save(weather);
        FuelCalculation calculation = new FuelCalculation();
        calculation.setMission(mission);
        calculation.setWeatherSnapshot(weather);
        calculation.setCalculatedAt(LocalDateTime.parse(calculatedAt));
        calculation.setFeasible(true);
        calculation.setBingoFuelLb(bingo);
        calculation.setJokerFuelLb(joker);
        calculationRepository.save(calculation);
    }

    @Test
    @Tag("REQ-KNEE-02")
    @DisplayName("REQ-KNEE-02: Pilot yalnızca kendi APPROVED görevlerini, son hesabın BINGO/JOKER değerleriyle görür")
    void onlyOwnApprovedMissions() throws Exception {
        Mission approvedLast = mission("Son Onaylanan", PILOT, MissionStatus.APPROVED);
        Mission approvedFirst = mission("İlk Onaylanan", PILOT, MissionStatus.APPROVED);
        mission("Taslak", PILOT, MissionStatus.DRAFT);
        mission("İncelemede", PILOT, MissionStatus.PENDING_REVIEW);
        mission("Revizyonda", PILOT, MissionStatus.REVISION_REQUESTED);
        approve(mission("Başka Pilotun", OTHER_PILOT, MissionStatus.APPROVED));
        // Onay sırası, oluşturma sırasının tersi: liste onay zamanına göre sıralanmalı
        approve(approvedFirst);
        approve(approvedLast);
        calculation(approvedLast, "2026-03-02T10:00:00", 2000, 3000); // son hesap (REQ-CALC-10: joker = bingo + 1000)
        calculation(approvedLast, "2026-03-01T10:00:00", 1500, 2500);

        mockMvc.perform(get(URL).session(sessionOf(PILOT)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].missionId").value(approvedLast.getId()))
            .andExpect(jsonPath("$[0].missionName").value("Son Onaylanan"))
            .andExpect(jsonPath("$[0].aircraftTailNumber").value("91-0011"))
            .andExpect(jsonPath("$[0].aircraftTypeName").value("F-16C Blok 50"))
            .andExpect(jsonPath("$[0].approvedAt").isNotEmpty())
            .andExpect(jsonPath("$[0].bingoFuelLb").value(2000.0))
            .andExpect(jsonPath("$[0].jokerFuelLb").value(3000.0))
            .andExpect(jsonPath("$[1].missionId").value(approvedFirst.getId()));
    }

    @ParameterizedTest(name = "{0} → 403")
    @ValueSource(strings = {"900001", ADMIN, PLANNER})
    @Tag("REQ-AUTH-05")
    @DisplayName("REQ-AUTH-05: Uçuş kartları listesi PILOT dışındaki rollere kapalı")
    void otherRolesAreForbidden(String serviceNumber) throws Exception {
        mockMvc.perform(get(URL).session(sessionOf(serviceNumber))).andExpect(status().isForbidden());
    }
}
