package com.casfms.aigen.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.casfms.domain.AircraftType;
import com.casfms.domain.Hardpoint;
import com.casfms.exception.ConflictException;
import com.casfms.repository.AircraftTypeRepository;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MissionLoadoutRepository;
import com.casfms.repository.MunitionRepository;
import com.casfms.service.HardpointService;

@Tag("AI-AGENT")
class HardpointServiceAiGenTest {

    @Mock
    private HardpointRepository hardpointRepository;
    @Mock
    private AircraftTypeRepository aircraftTypeRepository;
    @Mock
    private HardpointCompatibilityRepository compatibilityRepository;
    @Mock
    private MunitionRepository munitionRepository;
    @Mock
    private MissionLoadoutRepository loadoutRepository;

    @InjectMocks
    private HardpointService hardpointService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("İstasyon görevde kullanıldığında silme işlemi çakışma hatası fırlatır")
    void deleteWhenHardpointInUseShouldThrowConflictException() {
        // Arrange
        Long hardpointId = 1L;
        Hardpoint hardpoint = new Hardpoint();
        hardpoint.setId(hardpointId);
        AircraftType aircraftType = new AircraftType();
        aircraftType.setId(10L);
        hardpoint.setAircraftType(aircraftType);

        when(hardpointRepository.findById(hardpointId)).thenReturn(Optional.of(hardpoint));
        when(loadoutRepository.existsByHardpointId(hardpointId)).thenReturn(true);

        // Act & Assert
        assertThatThrownBy(() -> hardpointService.delete(hardpointId))
            .isInstanceOf(ConflictException.class)
            .hasMessage("Bu istasyon bir görevde kullanıldığı için silinemez");
    }
}
