package com.casfms.service;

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

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.domain.AircraftType;
import com.casfms.domain.Hardpoint;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionStatus;
import com.casfms.domain.Munition;
import com.casfms.domain.Role;
import com.casfms.dto.LoadoutItemRequest;
import com.casfms.exception.BusinessRuleException;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MunitionRepository;

@ExtendWith(MockitoExtension.class)
class MissionLoadoutServiceTest {

    private static final long MISSION_ID = 10L;
    private static final long HARDPOINT_ID = 5L;
    private static final long MUNITION_ID = 7L;

    @Mock private MissionRepository missionRepository;
    @Mock private HardpointRepository hardpointRepository;
    @Mock private MunitionRepository munitionRepository;
    @Mock private HardpointCompatibilityRepository compatibilityRepository;
    @InjectMocks private MissionLoadoutService service;

    private final AircraftType f16 = f16Type(1L);

    /** DRAFT görev, 91-0011 benzeri F-16 atanmış. */
    private Mission assignedMission() {
        Mission mission = mission(MISSION_ID, MissionStatus.DRAFT,
            user(1L, PLANNER_SN, Role.PLANNER, true));
        mission.setAircraft(aircraft(20L, f16));
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        return mission;
    }

    /** Hardpoint ve mühimmat kayıtlarını ve uyumluluk sonucunu bağlar. */
    private void stub(Hardpoint hardpoint, Munition munition, boolean compatible) {
        when(hardpointRepository.findById(HARDPOINT_ID)).thenReturn(Optional.of(hardpoint));
        when(munitionRepository.findById(MUNITION_ID)).thenReturn(Optional.of(munition));
        when(compatibilityRepository.existsByHardpointIdAndMunitionId(HARDPOINT_ID, MUNITION_ID)).thenReturn(compatible);
    }

    private static List<LoadoutItemRequest> item() {
        return List.of(new LoadoutItemRequest(HARDPOINT_ID, MUNITION_ID));
    }

    @Test
    @Tag("REQ-MSN-03")
    @DisplayName("REQ-MSN-03: Uyumsuz mühimmat → 422, mesajda istasyon no")
    void incompatibleMunitionIsRejected() {
        assignedMission();
        stub(hardpoint(HARDPOINT_ID, f16, 1, 450), munition(MUNITION_ID, "Mk-82", 500, 6), false);

        assertThatThrownBy(() -> service.replace(MISSION_ID, item(), PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("İstasyon 1: uyumsuz yük");
        verify(missionRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-MSN-03")
    @DisplayName("REQ-MSN-03: Azami yükü aşan kayıt → 422, mesajda istasyon no")
    void overloadedStationIsRejected() {
        assignedMission();
        stub(hardpoint(HARDPOINT_ID, f16, 3, 3500), munition(MUNITION_ID, "Ağır", 3501, 10), true);

        assertThatThrownBy(() -> service.replace(MISSION_ID, item(), PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("İstasyon 3: azami yük aşıldı");
        verify(missionRepository, never()).save(any());
    }

    @Test
    @Tag("REQ-MSN-03")
    @DisplayName("REQ-MSN-03: Kayıt ağırlığı azami yüke tam eşitse kabul edilir (sınır değer)")
    void loadEqualToMaximumIsAccepted() {
        Mission mission = assignedMission();
        stub(hardpoint(HARDPOINT_ID, f16, 3, 500), munition(MUNITION_ID, "Mk-82", 500, 6), true);
        when(missionRepository.save(any(Mission.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.replace(MISSION_ID, item(), PLANNER_SN);

        assertThat(mission.getLoadouts()).hasSize(1);
        assertThat(mission.getLoadouts().get(0).getMunition().getName()).isEqualTo("Mk-82");
        verify(missionRepository).save(mission);
    }

    @Test
    @Tag("REQ-MSN-03")
    @DisplayName("REQ-MSN-03: İstasyon başka uçak tipine aitse → 422")
    void stationOfOtherTypeIsRejected() {
        assignedMission();
        AircraftType f4 = f16Type(2L);
        stub(hardpoint(HARDPOINT_ID, f4, 2, 3000), munition(MUNITION_ID, "Mk-82", 500, 6), true);

        assertThatThrownBy(() -> service.replace(MISSION_ID, item(), PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("İstasyon 2: bu uçak tipine ait değil");
    }

    @Test
    @Tag("REQ-MSN-03")
    @DisplayName("REQ-MSN-03: Uçak atanmadan yükleme yapılamaz → 422")
    void loadoutRequiresAircraft() {
        Mission mission = mission(MISSION_ID, MissionStatus.DRAFT, user(1L, PLANNER_SN, Role.PLANNER, true));
        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));

        assertThatThrownBy(() -> service.replace(MISSION_ID, item(), PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Yükleme için önce göreve uçak atanmalıdır");
    }

    @Test
    @Tag("REQ-MSN-03")
    @DisplayName("REQ-MSN-03: Kural ihlali olan istekte mevcut yükleme silinmez")
    void existingLoadoutIsKeptWhenValidationFails() {
        Mission mission = assignedMission();
        MissionServiceTest.addLoadout(mission, f16, 9, 450, 99L);
        stub(hardpoint(HARDPOINT_ID, f16, 1, 450), munition(MUNITION_ID, "Mk-82", 500, 6), false);

        assertThatThrownBy(() -> service.replace(MISSION_ID, item(), PLANNER_SN))
            .isInstanceOf(BusinessRuleException.class);
        assertThat(mission.getLoadouts()).hasSize(1);
    }
}
