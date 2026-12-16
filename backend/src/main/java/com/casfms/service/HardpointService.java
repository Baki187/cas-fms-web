package com.casfms.service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.Hardpoint;
import com.casfms.domain.HardpointCompatibility;
import com.casfms.domain.Munition;
import com.casfms.dto.HardpointRequest;
import com.casfms.dto.HardpointResponse;
import com.casfms.dto.MunitionResponse;
import com.casfms.exception.ConflictException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.AircraftTypeRepository;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MissionLoadoutRepository;
import com.casfms.repository.MunitionRepository;

import lombok.RequiredArgsConstructor;

/** İstasyonlar (REQ-INV-04) ve istasyon-mühimmat uyumluluğu (REQ-INV-02). */
@Service
@RequiredArgsConstructor
@Transactional
public class HardpointService {

    private static final String DUPLICATE_STATION = "Bu uçak tipinde aynı numaralı istasyon zaten var";

    private final HardpointRepository hardpointRepository;
    private final AircraftTypeRepository aircraftTypeRepository;
    private final HardpointCompatibilityRepository compatibilityRepository;
    private final MunitionRepository munitionRepository;
    private final MissionLoadoutRepository loadoutRepository;

    @Transactional(readOnly = true)
    public List<HardpointResponse> list(Long aircraftTypeId) {
        requireType(aircraftTypeId);
        return hardpointRepository.findByAircraftTypeIdOrderByStationNo(aircraftTypeId).stream()
            .map(HardpointResponse::from).toList();
    }

    public HardpointResponse create(Long aircraftTypeId, HardpointRequest request) {
        requireType(aircraftTypeId);
        if (hardpointRepository.existsByAircraftTypeIdAndStationNo(aircraftTypeId, request.stationNo())) {
            throw new ConflictException(DUPLICATE_STATION);
        }
        Hardpoint hardpoint = new Hardpoint();
        hardpoint.setAircraftType(aircraftTypeRepository.getReferenceById(aircraftTypeId));
        apply(hardpoint, request);
        return HardpointResponse.from(hardpointRepository.save(hardpoint));
    }

    public HardpointResponse update(Long id, HardpointRequest request) {
        Hardpoint hardpoint = find(id);
        if (hardpointRepository.existsByAircraftTypeIdAndStationNoAndIdNot(
                hardpoint.getAircraftType().getId(), request.stationNo(), id)) {
            throw new ConflictException(DUPLICATE_STATION);
        }
        apply(hardpoint, request);
        return HardpointResponse.from(hardpoint);
    }

    public void delete(Long id) {
        Hardpoint hardpoint = find(id);
        if (loadoutRepository.existsByHardpointId(id)) {
            throw new ConflictException("Bu istasyon bir görevde kullanıldığı için silinemez");
        }
        compatibilityRepository.deleteByHardpointId(id);
        hardpointRepository.delete(hardpoint);
    }

    @Transactional(readOnly = true)
    public List<MunitionResponse> compatibility(Long hardpointId) {
        find(hardpointId);
        return toResponses(compatibilityRepository.findByHardpointId(hardpointId).stream()
            .map(HardpointCompatibility::getMunition).toList());
    }

    /** Listeyi tamamen değiştirir: listede olmayanlar silinir, yeni olanlar eklenir. */
    public List<MunitionResponse> replaceCompatibility(Long hardpointId, List<Long> munitionIds) {
        Hardpoint hardpoint = find(hardpointId);
        Set<Long> wanted = new HashSet<>(munitionIds);
        List<Munition> munitions = munitionRepository.findAllById(wanted);
        if (munitions.size() != wanted.size()) {
            throw new NotFoundException("Mühimmat bulunamadı");
        }

        Set<Long> existing = new HashSet<>();
        for (HardpointCompatibility current : compatibilityRepository.findByHardpointId(hardpointId)) {
            Long munitionId = current.getMunition().getId();
            if (wanted.contains(munitionId)) {
                existing.add(munitionId);
            } else {
                compatibilityRepository.delete(current);
            }
        }
        for (Munition munition : munitions) {
            if (!existing.contains(munition.getId())) {
                HardpointCompatibility added = new HardpointCompatibility();
                added.setHardpoint(hardpoint);
                added.setMunition(munition);
                compatibilityRepository.save(added);
            }
        }
        return toResponses(munitions);
    }

    private List<MunitionResponse> toResponses(List<Munition> munitions) {
        return munitions.stream()
            .sorted(Comparator.comparing(Munition::getName))
            .map(MunitionResponse::from)
            .toList();
    }

    private Hardpoint find(Long id) {
        return hardpointRepository.findById(id).orElseThrow(() -> new NotFoundException("İstasyon bulunamadı"));
    }

    private void requireType(Long aircraftTypeId) {
        if (!aircraftTypeRepository.existsById(aircraftTypeId)) {
            throw new NotFoundException("Uçak tipi bulunamadı");
        }
    }

    private void apply(Hardpoint hardpoint, HardpointRequest request) {
        hardpoint.setStationNo(request.stationNo());
        hardpoint.setMaxLoadLb(request.maxLoadLb());
        hardpoint.setPosX(request.posX());
        hardpoint.setPosY(request.posY());
        hardpoint.setPosZ(request.posZ());
    }
}
