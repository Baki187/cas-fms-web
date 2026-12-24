package com.casfms.dto;

import java.util.List;

/** Pilot panosu (REQ-DASH-02). lastApproved, pilot henüz görev onaylamadıysa null. */
public record PilotDashboardResponse(
    long pendingCount,
    List<MissionSummaryResponse> pendingMissions,
    long approvedCount,
    ApprovedMission lastApproved
) {

    /** Son onaylanan görev ve son hesabındaki yakıt eşikleri. */
    public record ApprovedMission(Long id, String name, Double bingoFuelLb, Double jokerFuelLb) {
    }
}
