package com.casfms.service;

import static com.casfms.service.MissionFixtures.f16Type;
import static com.casfms.service.MissionFixtures.hardpoint;
import static com.casfms.service.MissionFixtures.munition;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

import com.casfms.calc.FuelFormulas;
import com.casfms.calc.StationLoad;
import com.casfms.domain.AircraftType;
import com.casfms.domain.Hardpoint;
import com.casfms.domain.Munition;
import com.casfms.dto.LoadoutItemRequest;
import com.casfms.dto.LoadoutPreviewRequest;
import com.casfms.dto.LoadoutPreviewResponse;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.AircraftTypeRepository;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MunitionRepository;

@ExtendWith(MockitoExtension.class)
class LoadoutPreviewServiceTest {

    @Mock private AircraftTypeRepository aircraftTypeRepository;
    @Mock private HardpointRepository hardpointRepository;
    @Mock private MunitionRepository munitionRepository;
    @Mock private HardpointCompatibilityRepository compatibilityRepository;
    @InjectMocks private LoadoutPreviewService service;

    private void register(Hardpoint hardpoint, Munition munition, boolean compatible) {
        when(hardpointRepository.findById(hardpoint.getId())).thenReturn(Optional.of(hardpoint));
        when(munitionRepository.findById(munition.getId())).thenReturn(Optional.of(munition));
        when(compatibilityRepository.existsByHardpointIdAndMunitionId(hardpoint.getId(), munition.getId()))
            .thenReturn(compatible);
    }

    @Test
    @Tag("REQ-MSN-04")
    @DisplayName("REQ-MSN-04: Önizleme değerleri FuelFormulas sonuçlarıyla birebir aynıdır")
    void previewMatchesFuelFormulas() {
        AircraftType type = f16Type(1L);
        when(aircraftTypeRepository.findById(1L)).thenReturn(Optional.of(type));
        Munition mk82 = munition(50L, "Mk-82", 500, 6);
        Munition aselpod = munition(51L, "ASELPOD", 450, 4);
        Hardpoint station3 = hardpoint(30L, type, 3, 3500);
        Hardpoint station5 = hardpoint(32L, type, 5, 2200);
        register(station3, mk82, true);
        register(station5, aselpod, true);

        LoadoutPreviewResponse response = service.preview(new LoadoutPreviewRequest(1L, List.of(
            new LoadoutItemRequest(30L, 50L),
            new LoadoutItemRequest(32L, 51L))));

        List<StationLoad> loads = List.of(
            new StationLoad(3, 3500, 500, 6, true),
            new StationLoad(5, 2200, 450, 4, true));
        double expectedDrag = FuelFormulas.totalDragIndex(loads);
        double expectedGross = FuelFormulas.grossWeight(type.getEmptyWeightLb(), loads, type.getInternalFuelLb());
        double expectedFlow = FuelFormulas.fuelFlow(type.getBaseFuelFlowLbPerHr(), expectedDrag);

        assertThat(response.totalDragIndex()).isEqualTo(expectedDrag);
        assertThat(response.grossWeightLb()).isEqualTo(expectedGross);
        assertThat(response.fuelFlowLbPerHr()).isEqualTo(expectedFlow);
        assertThat(response.warnings()).isEmpty();
    }

    @Test
    @Tag("REQ-MSN-04")
    @DisplayName("REQ-MSN-04: Kural ihlali hata değil, warnings listesinde döner")
    void violationsBecomeWarnings() {
        AircraftType type = f16Type(1L);
        type.setMtowLb(20000); // boş 19000 + yük → MTOW aşımı
        when(aircraftTypeRepository.findById(1L)).thenReturn(Optional.of(type));
        Munition heavy = munition(50L, "Ağır", 2000, 13);
        register(hardpoint(30L, type, 1, 450), heavy, false);

        LoadoutPreviewResponse response = service.preview(new LoadoutPreviewRequest(1L, List.of(
            new LoadoutItemRequest(30L, 50L))));

        assertThat(response.warnings()).containsExactly(
            "İstasyon 1: uyumsuz yük",
            "İstasyon 1: azami yük aşıldı",
            "Brüt ağırlık azami kalkış ağırlığını (MTOW) aşıyor");
    }

    @Test
    @Tag("REQ-MSN-04")
    @DisplayName("REQ-MSN-04: Olmayan uçak tipi → 404")
    void unknownAircraftTypeIsNotFound() {
        when(aircraftTypeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.preview(new LoadoutPreviewRequest(99L, List.of())))
            .isInstanceOf(NotFoundException.class)
            .hasMessage("Uçak tipi bulunamadı");
    }
}
