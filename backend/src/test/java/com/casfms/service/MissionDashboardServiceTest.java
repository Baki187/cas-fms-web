package com.casfms.service;

import static com.casfms.service.MissionFixtures.PLANNER_SN;
import static com.casfms.service.MissionFixtures.mission;
import static com.casfms.service.MissionFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.domain.Mission;
import com.casfms.domain.MissionReview;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.ReviewDecision;
import com.casfms.domain.Role;
import com.casfms.dto.PlannerDashboardResponse.RevisionMission;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MissionRepository.StatusCount;
import com.casfms.repository.MissionReviewRepository;

@ExtendWith(MockitoExtension.class)
@Tag("REQ-DASH-02")
class MissionDashboardServiceTest {

    @Mock private MissionRepository missionRepository;
    @Mock private MissionReviewRepository reviewRepository;
    @Mock private FuelCalculationRepository calculationRepository;
    @InjectMocks private MissionDashboardService service;

    @Test
    @DisplayName("REQ-DASH-02: Planlamacı panosu 4 durumun sayılarını doğru eşler")
    void statusCountsAreMapped() {
        when(missionRepository.countByStatusForPlanner(PLANNER_SN)).thenReturn(List.of(
            new StatusCount(MissionStatus.APPROVED, 4),
            new StatusCount(MissionStatus.DRAFT, 3),
            new StatusCount(MissionStatus.REVISION_REQUESTED, 1),
            new StatusCount(MissionStatus.PENDING_REVIEW, 2)));

        assertThat(service.planner(PLANNER_SN).statusCounts()).containsExactlyInAnyOrderEntriesOf(Map.of(
            MissionStatus.DRAFT, 3L,
            MissionStatus.PENDING_REVIEW, 2L,
            MissionStatus.APPROVED, 4L,
            MissionStatus.REVISION_REQUESTED, 1L));
    }

    @Test
    @DisplayName("REQ-DASH-02: Hiç görevi olmayan durumlar 0 olarak yer alır")
    void missingStatusesAreZero() {
        when(missionRepository.countByStatusForPlanner(PLANNER_SN))
            .thenReturn(List.of(new StatusCount(MissionStatus.DRAFT, 5)));

        assertThat(service.planner(PLANNER_SN).statusCounts()).containsExactlyInAnyOrderEntriesOf(Map.of(
            MissionStatus.DRAFT, 5L,
            MissionStatus.PENDING_REVIEW, 0L,
            MissionStatus.APPROVED, 0L,
            MissionStatus.REVISION_REQUESTED, 0L));
    }

    @Test
    @DisplayName("REQ-DASH-02: Revizyon istenen görev, pilotun son revizyon notuyla listelenir")
    void revisionMissionsCarryLastNote() {
        Mission revised = mission(7L, MissionStatus.REVISION_REQUESTED, user(2L, PLANNER_SN, Role.PLANNER, true));
        MissionReview review = new MissionReview();
        review.setNote("Rota yeniden çizilmeli");
        when(missionRepository.findByPlannerServiceNumberAndStatusOrderByCreatedAtDescIdDesc(
            PLANNER_SN, MissionStatus.REVISION_REQUESTED)).thenReturn(List.of(revised));
        when(reviewRepository.findFirstByMissionIdAndDecisionOrderByCreatedAtDescIdDesc(7L, ReviewDecision.REVISION))
            .thenReturn(Optional.of(review));

        assertThat(service.planner(PLANNER_SN).revisionMissions())
            .containsExactly(new RevisionMission(7L, "Görev", "Rota yeniden çizilmeli"));
    }
}
