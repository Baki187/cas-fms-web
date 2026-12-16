package com.casfms.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.AircraftType;
import com.casfms.domain.Hardpoint;
import com.casfms.dto.AircraftTypeRequest;
import com.casfms.dto.AircraftTypeResponse;
import com.casfms.exception.ConflictException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.AircraftTypeRepository;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MissionLoadoutRepository;

import lombok.RequiredArgsConstructor;

/** Uçak tipi performans verisi (REQ-INV-03). Değer kuralları DTO'dadır. */
@Service
@RequiredArgsConstructor
@Transactional
public class AircraftTypeService {

    private static final String DUPLICATE_NAME = "Bu adda bir uçak tipi zaten var";

    private final AircraftTypeRepository aircraftTypeRepository;
    private final AircraftRepository aircraftRepository;
    private final HardpointRepository hardpointRepository;
    private final HardpointCompatibilityRepository compatibilityRepository;
    private final MissionLoadoutRepository loadoutRepository;

    @Transactional(readOnly = true)
    public List<AircraftTypeResponse> list() {
        return aircraftTypeRepository.findAll(Sort.by("name")).stream().map(AircraftTypeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AircraftTypeResponse get(Long id) {
        return AircraftTypeResponse.from(find(id));
    }

    public AircraftTypeResponse create(AircraftTypeRequest request) {
        if (aircraftTypeRepository.existsByName(request.name())) {
            throw new ConflictException(DUPLICATE_NAME);
        }
        AircraftType type = new AircraftType();
        apply(type, request);
        return AircraftTypeResponse.from(aircraftTypeRepository.save(type));
    }

    public AircraftTypeResponse update(Long id, AircraftTypeRequest request) {
        AircraftType type = find(id);
        if (aircraftTypeRepository.existsByNameAndIdNot(request.name(), id)) {
            throw new ConflictException(DUPLICATE_NAME);
        }
        apply(type, request);
        return AircraftTypeResponse.from(type);
    }

    /** Bağlı uçak varsa silinemez. Tipin istasyonları ve uyumluluk kayıtları tiple birlikte silinir. */
    public void delete(Long id) {
        AircraftType type = find(id);
        if (aircraftRepository.existsByAircraftTypeId(id)) {
            throw new ConflictException("Bu tipe bağlı uçak olduğu için silinemez");
        }
        if (loadoutRepository.existsByHardpointAircraftTypeId(id)) {
            throw new ConflictException("Bu tipin istasyonları bir görevde kullanıldığı için silinemez");
        }
        List<Hardpoint> hardpoints = hardpointRepository.findByAircraftTypeIdOrderByStationNo(id);
        hardpoints.forEach(h -> compatibilityRepository.deleteByHardpointId(h.getId()));
        hardpointRepository.deleteAll(hardpoints);
        aircraftTypeRepository.delete(type);
    }

    private AircraftType find(Long id) {
        return aircraftTypeRepository.findById(id).orElseThrow(() -> new NotFoundException("Uçak tipi bulunamadı"));
    }

    private void apply(AircraftType type, AircraftTypeRequest request) {
        type.setName(request.name());
        type.setCategory(request.category());
        type.setEmptyWeightLb(request.emptyWeightLb());
        type.setMtowLb(request.mtowLb());
        type.setInternalFuelLb(request.internalFuelLb());
        type.setBaseFuelFlowLbPerHr(request.baseFuelFlowLbPerHr());
        type.setCruiseSpeedKt(request.cruiseSpeedKt());
        type.setModelFile(request.modelFile());
    }
}
