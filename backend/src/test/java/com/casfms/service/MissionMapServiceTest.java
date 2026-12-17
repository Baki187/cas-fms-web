package com.casfms.service;

import static com.casfms.service.MissionFixtures.PLANNER_SN;
import static com.casfms.service.MissionFixtures.mission;
import static com.casfms.service.MissionFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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

import com.casfms.domain.Mission;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.Role;
import com.casfms.domain.WaypointType;
import com.casfms.domain.ThreatType;
import com.casfms.dto.ThreatSiteRequest;
import com.casfms.dto.WaypointRequest;
import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.ThreatTypeRepository;

@ExtendWith(MockitoExtension.class)
class MissionMapServiceTest {

    private static final long MISSION_ID = 10L;

    @Mock private MissionRepository missionRepository;
    @Mock private ThreatTypeRepository threatTypeRepository;
    @InjectMocks private MissionMapService service;

    private void editableMission() {
        Mission mission = mission(MISSION_ID, MissionStatus.DRAFT, user(1L, PLANNER_SN, Role.PLANNER, true));
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
    }

    private static WaypointRequest point(WaypointType type) {
        return new WaypointRequest(type, 38.0, 39.0);
    }

    @Test
    @Tag("REQ-MSN-06")
    @DisplayName("REQ-MSN-06: Tehdit konumu tip ve koordinatıyla kaydedilir, eski liste değişir")
    void threatSitesReplaceExistingList() {
        Mission mission = mission(MISSION_ID, MissionStatus.DRAFT, user(1L, PLANNER_SN, Role.PLANNER, true));
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        ThreatType sa6 = new ThreatType();
        sa6.setId(3L);
        sa6.setName("SA-6");
        sa6.setEngagementRadiusNm(13);
        when(threatTypeRepository.findById(3L)).thenReturn(Optional.of(sa6));
        when(missionRepository.save(any(Mission.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.replaceThreatSites(MISSION_ID, List.of(new ThreatSiteRequest(3L, 38.0, 39.0)), PLANNER_SN);
        service.replaceThreatSites(MISSION_ID, List.of(new ThreatSiteRequest(3L, 37.5, 40.0)), PLANNER_SN);

        assertThat(mission.getThreatSites()).hasSize(1);
        assertThat(mission.getThreatSites().get(0).getThreatType()).isSameAs(sa6);
        assertThat(mission.getThreatSites().get(0).getLatitude()).isEqualTo(37.5);
    }

    @Test
    @Tag("REQ-MSN-06")
    @DisplayName("REQ-MSN-06: Olmayan tehdit tipi → 404, görev kaydedilmez")
    void unknownThreatTypeIsNotFound() {
        editableMission();
        when(threatTypeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.replaceThreatSites(MISSION_ID,
                List.of(new ThreatSiteRequest(99L, 38.0, 39.0)), PLANNER_SN))
            .isInstanceOf(NotFoundException.class)
            .hasMessage("Tehdit tipi bulunamadı");
        verify(missionRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-MSN-05")
    @DisplayName("REQ-MSN-05: Tek nokta → 422 (en az 2 nokta)")
    void singlePointRouteIsRejected() {
        editableMission();

        assertThatThrownBy(() -> service.replaceWaypoints(MISSION_ID, List.of(point(WaypointType.BASE)), PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Rota en az 2 noktadan oluşmalıdır");
        verify(missionRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-MSN-05")
    @DisplayName("REQ-MSN-05: İlk nokta BASE değilse → 422")
    void firstPointMustBeBase() {
        editableMission();
        List<WaypointRequest> route = List.of(point(WaypointType.IP), point(WaypointType.TARGET), point(WaypointType.BASE));

        assertThatThrownBy(() -> service.replaceWaypoints(MISSION_ID, route, PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("İlk rota noktası üs (BASE) olmalıdır");
    }

    @Test
    @Tag("REQ-MSN-05")
    @DisplayName("REQ-MSN-05: Son nokta BASE değilse → 422")
    void lastPointMustBeBase() {
        editableMission();
        List<WaypointRequest> route = List.of(point(WaypointType.BASE), point(WaypointType.TARGET), point(WaypointType.IP));

        assertThatThrownBy(() -> service.replaceWaypoints(MISSION_ID, route, PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Son rota noktası üs (BASE) olmalıdır");
    }

    @Test
    @Tag("REQ-MSN-05")
    @DisplayName("REQ-MSN-05: TARGET yoksa → 422")
    void routeNeedsTarget() {
        editableMission();
        List<WaypointRequest> route = List.of(point(WaypointType.BASE), point(WaypointType.IP), point(WaypointType.BASE));

        assertThatThrownBy(() -> service.replaceWaypoints(MISSION_ID, route, PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Rotada en az bir hedef (TARGET) noktası bulunmalıdır");
    }

    @Test
    @Tag("REQ-MSN-05")
    @DisplayName("REQ-MSN-05: Geçerli rota sıra numarasıyla (1'den) kaydedilir")
    void validRouteIsStoredInOrder() {
        Mission mission = mission(MISSION_ID, MissionStatus.DRAFT, user(1L, PLANNER_SN, Role.PLANNER, true));
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(missionRepository.save(any(Mission.class))).thenAnswer(invocation -> invocation.getArgument(0));
        List<WaypointRequest> route = List.of(point(WaypointType.BASE), point(WaypointType.IP),
            point(WaypointType.TARGET), point(WaypointType.BASE));

        service.replaceWaypoints(MISSION_ID, route, PLANNER_SN);

        assertThat(mission.getWaypoints()).extracting(w -> w.getSequenceNo()).containsExactly(1, 2, 3, 4);
        assertThat(mission.getWaypoints()).extracting(w -> w.getType())
            .containsExactly(WaypointType.BASE, WaypointType.IP, WaypointType.TARGET, WaypointType.BASE);
    }
}
