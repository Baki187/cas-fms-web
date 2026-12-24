package com.casfms.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.casfms.domain.FuelCalculation;
import com.casfms.domain.MissionStatus;

/** Planlamacı panosu (REQ-DASH-02). statusCounts dört durumun hepsini içerir (görev yoksa 0). */
public record PlannerDashboardResponse(
    Map<MissionStatus, Long> statusCounts,
    List<RevisionMission> revisionMissions,
    List<RecentCalculation> recentCalculations
) {

    /** Revizyon istenen görev ve pilotun son revizyon notu. */
    public record RevisionMission(Long id, String name, String note) {
    }

    public record RecentCalculation(Long id, Long missionId, String missionName, boolean feasible,
                                    LocalDateTime calculatedAt) {

        public static RecentCalculation from(FuelCalculation c) {
            return new RecentCalculation(c.getId(), c.getMission().getId(), c.getMission().getName(),
                c.isFeasible(), c.getCalculatedAt());
        }
    }
}
