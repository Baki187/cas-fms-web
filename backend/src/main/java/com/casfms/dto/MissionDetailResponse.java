package com.casfms.dto;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import com.casfms.domain.Aircraft;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionLoadout;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.ThreatSite;
import com.casfms.domain.User;
import com.casfms.domain.Waypoint;
import com.casfms.domain.WaypointType;

/**
 * Görev detayı: uçak, pilot, yüklemeler (istasyon sırasıyla), rota noktaları (sıralı) ve bölgeler.
 * Pilot sicil no ile birlikte verilmez (PilotResponse ile aynı ilke).
 */
public record MissionDetailResponse(
    Long id,
    String name,
    MissionStatus status,
    int loiterMinutes,
    String plannerName,
    AircraftRef aircraft,
    PilotRef pilot,
    List<LoadoutItem> loadouts,
    List<WaypointItem> waypoints,
    List<ThreatSiteItem> threatSites,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

    public record AircraftRef(Long id, String tailNumber, Long aircraftTypeId, String aircraftTypeName) {
    }

    public record PilotRef(Long id, String rank, String fullName) {
    }

    public record LoadoutItem(Long hardpointId, int stationNo, double maxLoadLb,
                              Long munitionId, String munitionName, double weightLb, double dragIndex) {
    }

    public record WaypointItem(int sequenceNo, WaypointType type, double latitude, double longitude) {
    }

    public record ThreatSiteItem(Long id, Long threatTypeId, String threatTypeName, double engagementRadiusNm,
                                 double latitude, double longitude) {
    }

    public static MissionDetailResponse from(Mission m) {
        return new MissionDetailResponse(
            m.getId(), m.getName(), m.getStatus(), m.getLoiterMinutes(),
            m.getPlanner().getFullName(),
            aircraftRef(m.getAircraft()),
            pilotRef(m.getPilot()),
            m.getLoadouts().stream()
                .sorted(Comparator.comparingInt(l -> l.getHardpoint().getStationNo()))
                .map(MissionDetailResponse::loadoutItem)
                .toList(),
            m.getWaypoints().stream().map(MissionDetailResponse::waypointItem).toList(),
            m.getThreatSites().stream().map(MissionDetailResponse::threatSiteItem).toList(),
            m.getCreatedAt(), m.getUpdatedAt());
    }

    private static AircraftRef aircraftRef(Aircraft a) {
        return a == null ? null : new AircraftRef(a.getId(), a.getTailNumber(),
            a.getAircraftType().getId(), a.getAircraftType().getName());
    }

    private static PilotRef pilotRef(User pilot) {
        return pilot == null ? null : new PilotRef(pilot.getId(), pilot.getRank(), pilot.getFullName());
    }

    private static LoadoutItem loadoutItem(MissionLoadout l) {
        return new LoadoutItem(l.getHardpoint().getId(), l.getHardpoint().getStationNo(),
            l.getHardpoint().getMaxLoadLb(), l.getMunition().getId(), l.getMunition().getName(),
            l.getMunition().getWeightLb(), l.getMunition().getDragIndex());
    }

    private static WaypointItem waypointItem(Waypoint w) {
        return new WaypointItem(w.getSequenceNo(), w.getType(), w.getLatitude(), w.getLongitude());
    }

    private static ThreatSiteItem threatSiteItem(ThreatSite s) {
        return new ThreatSiteItem(s.getId(), s.getThreatType().getId(), s.getThreatType().getName(),
            s.getThreatType().getEngagementRadiusNm(), s.getLatitude(), s.getLongitude());
    }
}
