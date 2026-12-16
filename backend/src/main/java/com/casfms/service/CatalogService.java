package com.casfms.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.HardpointCompatibility;
import com.casfms.domain.Munition;
import com.casfms.domain.Role;
import com.casfms.dto.AircraftTypeDetailResponse;
import com.casfms.dto.HardpointResponse;
import com.casfms.dto.MunitionResponse;
import com.casfms.dto.PilotResponse;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/**
 * Planlamacının seçim listeleri. Önbellek yoktur: her istek veritabanından okur,
 * böylece yönetici değişikliği hemen yansır (REQ-INV-02).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {

    private final AircraftTypeService aircraftTypeService;
    private final HardpointRepository hardpointRepository;
    private final HardpointCompatibilityRepository compatibilityRepository;
    private final UserRepository userRepository;

    public AircraftTypeDetailResponse aircraftType(Long id) {
        var type = aircraftTypeService.get(id);
        Map<Long, List<Munition>> compatible = compatibilityRepository.findByHardpointAircraftTypeId(id).stream()
            .collect(Collectors.groupingBy(c -> c.getHardpoint().getId(),
                Collectors.mapping(HardpointCompatibility::getMunition, Collectors.toList())));

        var stations = hardpointRepository.findByAircraftTypeIdOrderByStationNo(id).stream()
            .map(h -> new AircraftTypeDetailResponse.Station(HardpointResponse.from(h),
                compatible.getOrDefault(h.getId(), List.of()).stream()
                    .sorted(Comparator.comparing(Munition::getName))
                    .map(MunitionResponse::from)
                    .toList()))
            .toList();
        return new AircraftTypeDetailResponse(type, stations);
    }

    /** Yalnızca askıda olmayan PILOT kullanıcıları (REQ-MSN-02). */
    public List<PilotResponse> activePilots() {
        return userRepository.findByRoleAndActiveTrueOrderByFullName(Role.PILOT).stream()
            .map(PilotResponse::from).toList();
    }
}
