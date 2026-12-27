package com.casfms.aigen.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Sort;

import com.casfms.domain.AircraftType;
import com.casfms.dto.AircraftTypeRequest;
import com.casfms.dto.AircraftTypeResponse;
import com.casfms.exception.ConflictException;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.AircraftTypeRepository;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MissionLoadoutRepository;
import com.casfms.service.AircraftTypeService;

@Tag("AI-AGENT")
class AircraftTypeServiceAiGenTest {

    @Mock
    private AircraftTypeRepository aircraftTypeRepository;
    @Mock
    private AircraftRepository aircraftRepository;
    @Mock
    private HardpointRepository hardpointRepository;
    @Mock
    private HardpointCompatibilityRepository compatibilityRepository;
    @Mock
    private MissionLoadoutRepository loadoutRepository;

    @InjectMocks
    private AircraftTypeService aircraftTypeService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("Uçak tiplerini ada göre sıralayarak listeler")
    void testList() {
        AircraftType type = new AircraftType();
        type.setId(1L);
        type.setName("F-16");

        when(aircraftTypeRepository.findAll(any(Sort.class))).thenReturn(List.of(type));

        List<AircraftTypeResponse> result = aircraftTypeService.list();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("F-16");
        verify(aircraftTypeRepository).findAll(any(Sort.class));
    }

    @Test
    @DisplayName("Var olan ada sahip uçak tipi oluşturulmak istendiğinde ConflictException fırlatır")
    void testCreateDuplicateName() {
        AircraftTypeRequest request = new AircraftTypeRequest("F-16", null, 100.0, 200.0, 50.0, 10.0, 300.0, "model.file");

        when(aircraftTypeRepository.existsByName("F-16")).thenReturn(true);

        assertThatThrownBy(() -> aircraftTypeService.create(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Bu adda bir uçak tipi zaten var");
    }

    @Test
    @DisplayName("Görev yükünde kullanılan uçak tipi silinmek istendiğinde ConflictException fırlatır")
    void testDeleteLoadoutConflict() {
        AircraftType type = new AircraftType();
        type.setId(1L);
        type.setName("F-16");

        when(aircraftTypeRepository.findById(1L)).thenReturn(Optional.of(type));
        when(aircraftRepository.existsByAircraftTypeId(1L)).thenReturn(false);
        when(loadoutRepository.existsByHardpointAircraftTypeId(1L)).thenReturn(true);

        assertThatThrownBy(() -> aircraftTypeService.delete(1L))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Bu tipin istasyonları bir görevde kullanıldığı için silinemez");
    }
}
