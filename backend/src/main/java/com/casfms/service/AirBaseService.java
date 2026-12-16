package com.casfms.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.AirBase;
import com.casfms.dto.AirBaseRequest;
import com.casfms.dto.AirBaseResponse;
import com.casfms.exception.ConflictException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.AirBaseRepository;
import com.casfms.repository.SquadronRepository;

import lombok.RequiredArgsConstructor;

/** Üsler (REQ-INV-05). */
@Service
@RequiredArgsConstructor
@Transactional
public class AirBaseService {

    private static final String DUPLICATE_ICAO = "Bu ICAO kodu zaten kayıtlı";

    private final AirBaseRepository airBaseRepository;
    private final SquadronRepository squadronRepository;

    @Transactional(readOnly = true)
    public List<AirBaseResponse> list() {
        return airBaseRepository.findAll(Sort.by("name")).stream().map(AirBaseResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AirBaseResponse get(Long id) {
        return AirBaseResponse.from(find(id));
    }

    public AirBaseResponse create(AirBaseRequest request) {
        if (airBaseRepository.existsByIcaoCode(request.icaoCode())) {
            throw new ConflictException(DUPLICATE_ICAO);
        }
        AirBase base = new AirBase();
        apply(base, request);
        return AirBaseResponse.from(airBaseRepository.save(base));
    }

    public AirBaseResponse update(Long id, AirBaseRequest request) {
        AirBase base = find(id);
        if (airBaseRepository.existsByIcaoCodeAndIdNot(request.icaoCode(), id)) {
            throw new ConflictException(DUPLICATE_ICAO);
        }
        apply(base, request);
        return AirBaseResponse.from(base);
    }

    public void delete(Long id) {
        AirBase base = find(id);
        if (squadronRepository.existsByAirBaseId(id)) {
            throw new ConflictException("Bu üsse bağlı filo olduğu için silinemez");
        }
        airBaseRepository.delete(base);
    }

    private AirBase find(Long id) {
        return airBaseRepository.findById(id).orElseThrow(() -> new NotFoundException("Üs bulunamadı"));
    }

    private void apply(AirBase base, AirBaseRequest request) {
        base.setName(request.name());
        base.setIcaoCode(request.icaoCode());
        base.setLatitude(request.latitude());
        base.setLongitude(request.longitude());
    }
}
