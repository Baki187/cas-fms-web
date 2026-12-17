package com.casfms.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.Mission;
import com.casfms.domain.ThreatSite;
import com.casfms.domain.ThreatType;
import com.casfms.domain.Waypoint;
import com.casfms.dto.MissionDetailResponse;
import com.casfms.dto.ThreatSiteRequest;
import com.casfms.dto.WaypointRequest;
import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.ThreatTypeRepository;

import lombok.RequiredArgsConstructor;

/** Görevin harita girdileri: rota noktaları ve SAM tehdit konumları (REQ-MSN-05, REQ-MSN-06). */
@Service
@RequiredArgsConstructor
@Transactional
public class MissionMapService {

    private final MissionRepository missionRepository;
    private final ThreatTypeRepository threatTypeRepository;

    /** Rota noktalarını tamamen değiştirir; sıra (1'den başlayan) listedeki sıradır. */
    public MissionDetailResponse replaceWaypoints(Long missionId, List<WaypointRequest> points, String serviceNumber) {
        Mission mission = MissionAccess.findEditable(missionRepository, missionId, serviceNumber);
        validateRoute(points);

        mission.getWaypoints().clear();
        missionRepository.flush(); // unique (görev, sıra no) kısıtı için eski noktalar önce silinsin
        for (int i = 0; i < points.size(); i++) {
            WaypointRequest point = points.get(i);
            Waypoint waypoint = new Waypoint();
            waypoint.setSequenceNo(i + 1);
            waypoint.setType(point.type());
            waypoint.setLatitude(point.latitude());
            waypoint.setLongitude(point.longitude());
            mission.addWaypoint(waypoint);
        }
        mission.touch();
        return MissionDetailResponse.from(missionRepository.save(mission));
    }

    /** Tehdit konumlarını tamamen değiştirir. Olmayan tehdit tipi → 404. */
    public MissionDetailResponse replaceThreatSites(Long missionId, List<ThreatSiteRequest> sites,
                                                    String serviceNumber) {
        Mission mission = MissionAccess.findEditable(missionRepository, missionId, serviceNumber);
        List<ThreatSite> threatSites = new ArrayList<>();
        for (ThreatSiteRequest site : sites) {
            ThreatType threatType = threatTypeRepository.findById(site.threatTypeId())
                .orElseThrow(() -> new NotFoundException("Tehdit tipi bulunamadı"));
            ThreatSite threatSite = new ThreatSite();
            threatSite.setThreatType(threatType);
            threatSite.setLatitude(site.latitude());
            threatSite.setLongitude(site.longitude());
            threatSites.add(threatSite);
        }

        mission.getThreatSites().clear();
        missionRepository.flush();
        threatSites.forEach(mission::addThreatSite);
        mission.touch();
        return MissionDetailResponse.from(missionRepository.save(mission));
    }

    /** REQ-MSN-05: en az 2 nokta, ilk ve son nokta BASE, en az bir TARGET. */
    static void validateRoute(List<WaypointRequest> points) {
        RouteRules.violation(points.stream().map(WaypointRequest::type).toList())
            .ifPresent(message -> {
                throw new BusinessRuleException(message);
            });
    }
}
