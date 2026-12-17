package com.casfms.service;

import static com.casfms.service.MissionFixtures.OTHER_PLANNER_SN;
import static com.casfms.service.MissionFixtures.PLANNER_SN;
import static com.casfms.service.MissionFixtures.aircraft;
import static com.casfms.service.MissionFixtures.f16Type;
import static com.casfms.service.MissionFixtures.hardpoint;
import static com.casfms.service.MissionFixtures.mission;
import static com.casfms.service.MissionFixtures.munition;
import static com.casfms.service.MissionFixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.domain.AircraftType;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionLoadout;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.dto.MissionRequest;
import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.ForbiddenException;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class MissionServiceTest {

    private static final long MISSION_ID = 10L;

    @Mock private MissionRepository missionRepository;
    @Mock private UserRepository userRepository;
    @Mock private AircraftRepository aircraftRepository;
    @InjectMocks private MissionService service;

    private static MissionRequest request(Long aircraftId, Long pilotId) {
        return new MissionRequest("Görev Alfa", aircraftId, pilotId, 15);
    }

    private User planner() {
        return user(1L, PLANNER_SN, Role.PLANNER, true);
    }

    @ParameterizedTest(name = "durum {0}")
    @EnumSource(MissionStatus.class)
    @Tag("REQ-MSN-01")
    @Tag("REQ-FLOW-04")
    @DisplayName("REQ-MSN-01, REQ-FLOW-04: Düzenlenebilirlik karar tablosu (DRAFT, REVISION_REQUESTED → izin; diğerleri → 422)")
    void editabilityDecisionTable(MissionStatus status) {
        Mission mission = mission(MISSION_ID, status, planner());
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));

        boolean expectedEditable = switch (status) {
            case DRAFT, REVISION_REQUESTED -> true;
            case PENDING_REVIEW, APPROVED -> false;
        };

        if (expectedEditable) {
            when(missionRepository.save(any(Mission.class))).thenAnswer(invocation -> invocation.getArgument(0));
            service.update(MISSION_ID, request(null, null), PLANNER_SN);
            verify(missionRepository).save(mission);
            assertThat(mission.getName()).isEqualTo("Görev Alfa");
        } else {
            assertThatThrownBy(() -> service.update(MISSION_ID, request(null, null), PLANNER_SN))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("İncelemedeki veya onaylanmış görev değiştirilemez");
            verify(missionRepository, never()).save(any());
            assertThat(mission.getName()).isEqualTo("Görev");
        }
    }

    @ParameterizedTest(name = "durum {0}")
    @EnumSource(value = MissionStatus.class, names = {"PENDING_REVIEW", "APPROVED"})
    @Tag("REQ-FLOW-04")
    @DisplayName("REQ-FLOW-04: İnceleme veya onaydaki görev silinemez; repository.delete çağrılmaz")
    void reviewedOrApprovedMissionCannotBeDeleted(MissionStatus status) {
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission(MISSION_ID, status, planner())));

        assertThatThrownBy(() -> service.delete(MISSION_ID, PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class);
        verify(missionRepository, never()).delete(any());
    }

    @Test
    @Tag("REQ-MSN-01")
    @DisplayName("REQ-MSN-01: Başka planlamacının görevine erişim → 403 ve Türkçe mesaj")
    void otherPlannerGetsForbidden() {
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission(MISSION_ID, MissionStatus.DRAFT, planner())));

        assertThatThrownBy(() -> service.get(MISSION_ID, OTHER_PLANNER_SN))
            .isInstanceOf(ForbiddenException.class)
            .hasMessage("Bu göreve erişim yetkiniz yok");
    }

    @Test
    @Tag("REQ-MSN-02")
    @DisplayName("REQ-MSN-02: PLANNER rolündeki kullanıcı pilot olarak atanamaz")
    void plannerRoleCannotBePilot() {
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission(MISSION_ID, MissionStatus.DRAFT, planner())));
        when(userRepository.findById(3L)).thenReturn(Optional.of(user(3L, OTHER_PLANNER_SN, Role.PLANNER, true)));

        assertThatThrownBy(() -> service.update(MISSION_ID, request(null, 3L), PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Seçilen kullanıcı aktif bir pilot değil");
        verify(missionRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-MSN-02")
    @DisplayName("REQ-MSN-02: Askıdaki PILOT pilot olarak atanamaz")
    void suspendedPilotCannotBeAssigned() {
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission(MISSION_ID, MissionStatus.DRAFT, planner())));
        when(userRepository.findById(4L)).thenReturn(Optional.of(user(4L, "300003", Role.PILOT, false)));

        assertThatThrownBy(() -> service.update(MISSION_ID, request(null, 4L), PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Seçilen kullanıcı aktif bir pilot değil");
        verify(missionRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-MSN-02")
    @DisplayName("REQ-MSN-02: Aktif PILOT kabul edilir")
    void activePilotIsAccepted() {
        Mission mission = mission(MISSION_ID, MissionStatus.DRAFT, planner());
        User pilot = user(5L, "300001", Role.PILOT, true);
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(userRepository.findById(5L)).thenReturn(Optional.of(pilot));
        when(missionRepository.save(any(Mission.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.update(MISSION_ID, request(null, 5L), PLANNER_SN);

        assertThat(mission.getPilot()).isSameAs(pilot);
        verify(missionRepository).save(mission);
    }

    @Test
    @Tag("REQ-MSN-03")
    @DisplayName("REQ-MSN-03: Uçak tipi değişince yüklemeler temizlenir")
    void changingAircraftTypeClearsLoadouts() {
        AircraftType f16 = f16Type(1L);
        AircraftType f4 = f16Type(2L);
        f4.setName("F-4E 2020");
        Mission mission = mission(MISSION_ID, MissionStatus.DRAFT, planner());
        mission.setAircraft(aircraft(20L, f16));
        addLoadout(mission, f16, 3, 500, 1L);
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(aircraftRepository.findById(30L)).thenReturn(Optional.of(aircraft(30L, f4)));
        when(missionRepository.save(any(Mission.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.update(MISSION_ID, request(30L, null), PLANNER_SN);

        assertThat(mission.getLoadouts()).isEmpty();
        verify(missionRepository).flush();
    }

    @Test
    @Tag("REQ-MSN-03")
    @DisplayName("REQ-MSN-03: Aynı tipte başka uçak seçilince yüklemeler korunur")
    void sameTypeAircraftKeepsLoadouts() {
        AircraftType f16 = f16Type(1L);
        Mission mission = mission(MISSION_ID, MissionStatus.DRAFT, planner());
        mission.setAircraft(aircraft(20L, f16));
        addLoadout(mission, f16, 3, 500, 1L);
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(aircraftRepository.findById(21L)).thenReturn(Optional.of(aircraft(21L, f16)));
        when(missionRepository.save(any(Mission.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.update(MISSION_ID, request(21L, null), PLANNER_SN);

        assertThat(mission.getLoadouts()).hasSize(1);
        verify(missionRepository, never()).flush();
    }

    /** Görev üzerine doğrudan yükleme kalemi ekler (birim testi kurulumu). */
    static void addLoadout(Mission mission, AircraftType type, int stationNo, double maxLoad, long munitionId) {
        MissionLoadout loadout = new MissionLoadout();
        loadout.setHardpoint(hardpoint(100L + stationNo, type, stationNo, maxLoad));
        loadout.setMunition(munition(munitionId, "Mk-82", 500, 6));
        mission.addLoadout(loadout);
    }
}
