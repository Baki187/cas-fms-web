package com.casfms.aigen.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.casfms.domain.Aircraft;
import com.casfms.domain.AircraftType;
import com.casfms.domain.Squadron;
import com.casfms.dto.AircraftRequest;
import com.casfms.exception.ConflictException;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.AircraftTypeRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.SquadronRepository;
import com.casfms.service.AircraftService;

@Tag("AI-AGENT")
class AircraftServiceAiGenTest {

    private AircraftRepository aircraftRepository;
    private AircraftTypeRepository aircraftTypeRepository;
    private SquadronRepository squadronRepository;
    private MissionRepository missionRepository;
    private AircraftService aircraftService;

    @BeforeEach
    void setUp() {
        aircraftRepository = Mockito.mock(AircraftRepository.class);
        aircraftTypeRepository = Mockito.mock(AircraftTypeRepository.class);
        squadronRepository = Mockito.mock(SquadronRepository.class);
        missionRepository = Mockito.mock(MissionRepository.class);
        aircraftService = new AircraftService(aircraftRepository, aircraftTypeRepository, squadronRepository, missionRepository);
    }

    @Test
    @DisplayName("Kuyruk numarası zaten kayıtlıysa uçak oluştururken ConflictException fırlatılır")
    void create_duplicateTailNumber_throwsConflictException() {
        AircraftRequest request = new AircraftRequest("TC-ABC", 1L, 1L);
        when(aircraftRepository.existsByTailNumber("TC-ABC")).thenReturn(true);

        assertThatThrownBy(() -> aircraftService.create(request))
            .isInstanceOf(ConflictException.class)
            .hasMessage("Bu kuyruk numarası zaten kayıtlı");
    }

    @Test
    @DisplayName("Uçak bir göreve atandığı durumlarda silinmek istendiğinde ConflictException fırlatılır")
    void delete_assignedToMission_throwsConflictException() {
        Long aircraftId = 10L;
        Aircraft aircraft = new Aircraft();
        aircraft.setId(aircraftId);

        when(aircraftRepository.findById(aircraftId)).thenReturn(Optional.of(aircraft));
        when(missionRepository.existsByAircraftId(aircraftId)).thenReturn(true);

        assertThatThrownBy(() -> aircraftService.delete(aircraftId))
            .isInstanceOf(ConflictException.class)
            .hasMessage("Bu uçak bir göreve atandığı için silinemez");
    }
}
