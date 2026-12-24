package com.casfms.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.FuelCalculation;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionReview;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.ReviewDecision;
import com.casfms.dto.MissionSummaryResponse;
import com.casfms.dto.PilotDashboardResponse;
import com.casfms.dto.PilotDashboardResponse.ApprovedMission;
import com.casfms.dto.PlannerDashboardResponse;
import com.casfms.dto.PlannerDashboardResponse.RecentCalculation;
import com.casfms.dto.PlannerDashboardResponse.RevisionMission;
import com.casfms.repository.FuelCalculationRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MissionReviewRepository;

import lombok.RequiredArgsConstructor;

/** Planlamacı ve pilot panoları (REQ-DASH-01, REQ-DASH-02). Herkes yalnızca kendi görevlerinin özetini görür. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MissionDashboardService {

    private final MissionRepository missionRepository;
    private final MissionReviewRepository reviewRepository;
    private final FuelCalculationRepository calculationRepository;

    public PlannerDashboardResponse planner(String serviceNumber) {
        Map<MissionStatus, Long> statusCounts = new EnumMap<>(MissionStatus.class);
        for (MissionStatus status : MissionStatus.values()) {
            statusCounts.put(status, 0L); // sorgu, görevi olmayan durumu döndürmez
        }
        missionRepository.countByStatusForPlanner(serviceNumber)
            .forEach(c -> statusCounts.put(c.status(), c.count()));

        List<RevisionMission> revisions = missionRepository
            .findByPlannerServiceNumberAndStatusOrderByCreatedAtDescIdDesc(serviceNumber, MissionStatus.REVISION_REQUESTED)
            .stream()
            .map(m -> new RevisionMission(m.getId(), m.getName(), lastRevisionNote(m)))
            .toList();
        List<RecentCalculation> calculations = calculationRepository
            .findTop5ByMissionPlannerServiceNumberOrderByCalculatedAtDescIdDesc(serviceNumber).stream()
            .map(RecentCalculation::from)
            .toList();
        return new PlannerDashboardResponse(statusCounts, revisions, calculations);
    }

    public PilotDashboardResponse pilot(String serviceNumber) {
        List<MissionSummaryResponse> pending = missionRepository
            .findByPilotServiceNumberAndStatusInOrderByCreatedAtDescIdDesc(serviceNumber, Set.of(MissionStatus.PENDING_REVIEW))
            .stream()
            .map(MissionSummaryResponse::from)
            .toList();
        // Onaylanan görev değiştirilemez (REQ-FLOW-04): son onay kararının görevi hâlâ APPROVED'dur
        ApprovedMission lastApproved = reviewRepository
            .findFirstByPilotServiceNumberAndDecisionOrderByCreatedAtDescIdDesc(serviceNumber, ReviewDecision.APPROVE)
            .map(review -> approved(review.getMission()))
            .orElse(null);
        return new PilotDashboardResponse(pending.size(), pending,
            missionRepository.countByPilotServiceNumberAndStatus(serviceNumber, MissionStatus.APPROVED), lastApproved);
    }

    private String lastRevisionNote(Mission mission) {
        return reviewRepository
            .findFirstByMissionIdAndDecisionOrderByCreatedAtDescIdDesc(mission.getId(), ReviewDecision.REVISION)
            .map(MissionReview::getNote)
            .orElse(null);
    }

    private ApprovedMission approved(Mission mission) {
        FuelCalculation latest = calculationRepository
            .findFirstByMissionIdOrderByCalculatedAtDescIdDesc(mission.getId()).orElse(null);
        return new ApprovedMission(mission.getId(), mission.getName(),
            latest == null ? null : latest.getBingoFuelLb(),
            latest == null ? null : latest.getJokerFuelLb());
    }
}
