package com.casfms.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.Aircraft;
import com.casfms.domain.AircraftType;
import com.casfms.domain.Squadron;
import com.casfms.dto.AircraftRequest;
import com.casfms.dto.AircraftResponse;
import com.casfms.exception.ConflictException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.AircraftTypeRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.SquadronRepository;

import lombok.RequiredArgsConstructor;

/** Uçaklar (REQ-INV-05). */
@Service
@RequiredArgsConstructor
@Transactional
public class AircraftService {

    private static final String DUPLICATE_TAIL = "Bu kuyruk numarası zaten kayıtlı";

    private final AircraftRepository aircraftRepository;
    private final AircraftTypeRepository aircraftTypeRepository;
    private final SquadronRepository squadronRepository;
    private final MissionRepository missionRepository;

    @Transactional(readOnly = true)
    public List<AircraftResponse> list() {
        return aircraftRepository.findAll(Sort.by("tailNumber")).stream().map(AircraftResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AircraftResponse get(Long id) {
        return AircraftResponse.from(find(id));
    }

    public AircraftResponse create(AircraftRequest request) {
        if (aircraftRepository.existsByTailNumber(request.tailNumber())) {
            throw new ConflictException(DUPLICATE_TAIL);
        }
        Aircraft aircraft = new Aircraft();
        apply(aircraft, request);
        return AircraftResponse.from(aircraftRepository.save(aircraft));
    }

    public AircraftResponse update(Long id, AircraftRequest request) {
        Aircraft aircraft = find(id);
        if (aircraftRepository.existsByTailNumberAndIdNot(request.tailNumber(), id)) {
            throw new ConflictException(DUPLICATE_TAIL);
        }
        apply(aircraft, request);
        return AircraftResponse.from(aircraft);
    }

    public void delete(Long id) {
        Aircraft aircraft = find(id);
        if (missionRepository.existsByAircraftId(id)) {
            throw new ConflictException("Bu uçak bir göreve atandığı için silinemez");
        }
        aircraftRepository.delete(aircraft);
    }

    private Aircraft find(Long id) {
        return aircraftRepository.findById(id).orElseThrow(() -> new NotFoundException("Uçak bulunamadı"));
    }

    private void apply(Aircraft aircraft, AircraftRequest request) {
        AircraftType type = aircraftTypeRepository.findById(request.aircraftTypeId())
            .orElseThrow(() -> new NotFoundException("Uçak tipi bulunamadı"));
        Squadron squadron = squadronRepository.findById(request.squadronId())
            .orElseThrow(() -> new NotFoundException("Filo bulunamadı"));
        aircraft.setTailNumber(request.tailNumber());
        aircraft.setAircraftType(type);
        aircraft.setSquadron(squadron);
    }
}
