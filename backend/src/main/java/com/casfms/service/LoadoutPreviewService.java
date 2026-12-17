package com.casfms.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

import lombok.RequiredArgsConstructor;

/**
 * Canlı gösterge önizlemesi (REQ-MSN-04). Kaydetmez. Hesap calc paketindeki {@link FuelFormulas} ile yapılır;
 * burada formül yazılmaz (tek doğruluk kaynağı). Kural ihlalleri hata değil, uyarı listesidir.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LoadoutPreviewService {

    private final AircraftTypeRepository aircraftTypeRepository;
    private final HardpointRepository hardpointRepository;
    private final MunitionRepository munitionRepository;
    private final HardpointCompatibilityRepository compatibilityRepository;

    public LoadoutPreviewResponse preview(LoadoutPreviewRequest request) {
        AircraftType type = aircraftTypeRepository.findById(request.aircraftTypeId())
            .orElseThrow(() -> new NotFoundException("Uçak tipi bulunamadı"));

        List<StationLoad> loads = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        for (LoadoutItemRequest item : request.items()) {
            Hardpoint hardpoint = hardpointRepository.findById(item.hardpointId())
                .orElseThrow(() -> new NotFoundException("İstasyon bulunamadı"));
            Munition munition = munitionRepository.findById(item.munitionId())
                .orElseThrow(() -> new NotFoundException("Mühimmat bulunamadı"));
            boolean compatible = compatibilityRepository.existsByHardpointIdAndMunitionId(
                hardpoint.getId(), munition.getId());

            warnings.addAll(LoadoutRules.stationViolations(hardpoint, munition, type.getId(), compatible));
            loads.add(new StationLoad(hardpoint.getStationNo(), hardpoint.getMaxLoadLb(),
                munition.getWeightLb(), munition.getDragIndex(), compatible));
        }

        double totalDragIndex = FuelFormulas.totalDragIndex(loads);
        double grossWeight = FuelFormulas.grossWeight(type.getEmptyWeightLb(), loads, type.getInternalFuelLb());
        double fuelFlow = FuelFormulas.fuelFlow(type.getBaseFuelFlowLbPerHr(), totalDragIndex);
        if (grossWeight > type.getMtowLb()) {
            warnings.add("Brüt ağırlık azami kalkış ağırlığını (MTOW) aşıyor");
        }
        return new LoadoutPreviewResponse(totalDragIndex, grossWeight, fuelFlow, List.copyOf(warnings));
    }
}
