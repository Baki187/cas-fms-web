package com.casfms.aigen.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.domain.FuelCalculation;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionReview;
import com.casfms.domain.ReviewDecision;
import com.casfms.dto.PilotDashboardResponse;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MissionReviewRepository;
import com.casfms.service.MissionDashboardService;

@ExtendWith(MockitoExtension.class)
@Tag("AI-AGENT")
class MissionDashboardServiceAiGenTest {

    @Mock private MissionRepository missionRepository;
    @Mock private MissionReviewRepository reviewRepository;
    @Mock private FuelCalculationRepository calculationRepository;
    @InjectMocks private MissionDashboardService service;

    @Test
    @DisplayName("Pilot panosunda onaylanmış görev için yakıt hesaplaması bulunduğunda yakıt değerleri döner")
    void pilotDashboardWhenApprovedMissionHasFuelCalculation() {
        String pilotSn = "PILOT-01";
        Mission mission = new Mission();
        mission.setId(10L);
        mission.setName("Test Görevi");

        MissionReview review = new MissionReview();
        review.setMission(mission);
        review.setDecision(ReviewDecision.APPROVE);

        FuelCalculation calc = new FuelCalculation();
        calc.setBingoFuelLb(1500.0);
        calc.setJokerFuelLb(2000.0);

        when(reviewRepository.findFirstByPilotServiceNumberAndDecisionOrderByCreatedAtDescIdDesc(pilotSn, ReviewDecision.APPROVE))
            .thenReturn(Optional.of(review));
        when(calculationRepository.findFirstByMissionIdOrderByCalculatedAtDescIdDesc(10L))
            .thenReturn(Optional.of(calc));
        when(missionRepository.countByPilotServiceNumberAndStatus(pilotSn, com.casfms.domain.MissionStatus.APPROVED))
            .thenReturn(1L);

        PilotDashboardResponse response = service.pilot(pilotSn);

        assertThat(response.lastApproved()).isNotNull();
        assertThat(response.lastApproved().bingoFuelLb()).isEqualTo(1500.0);
        assertThat(response.lastApproved().jokerFuelLb()).isEqualTo(2000.0);
    }

    @Test
    @DisplayName("Pilot panosunda onaylanmış görev için yakıt hesaplaması bulunmadığında yakıt değerleri null döner")
    void pilotDashboardWhenApprovedMissionHasNoFuelCalculation() {
        String pilotSn = "PILOT-02";
        Mission mission = new Mission();
        mission.setId(20L);
        mission.setName("Test Görevi 2");

        MissionReview review = new MissionReview();
        review.setMission(mission);
        review.setDecision(ReviewDecision.APPROVE);

        when(reviewRepository.findFirstByPilotServiceNumberAndDecisionOrderByCreatedAtDescIdDesc(pilotSn, ReviewDecision.APPROVE))
            .thenReturn(Optional.of(review));
        when(calculationRepository.findFirstByMissionIdOrderByCalculatedAtDescIdDesc(20L))
            .thenReturn(Optional.empty());
        when(missionRepository.countByPilotServiceNumberAndStatus(pilotSn, com.casfms.domain.MissionStatus.APPROVED))
            .thenReturn(1L);

        PilotDashboardResponse response = service.pilot(pilotSn);

        assertThat(response.lastApproved()).isNotNull();
        assertThat(response.lastApproved().bingoFuelLb()).isNull();
        assertThat(response.lastApproved().jokerFuelLb()).isNull();
    }
}
