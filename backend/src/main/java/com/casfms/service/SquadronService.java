package com.casfms.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.AirBase;
import com.casfms.domain.Squadron;
import com.casfms.dto.SquadronRequest;
import com.casfms.dto.SquadronResponse;
import com.casfms.exception.ConflictException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.AirBaseRepository;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.SquadronRepository;

import lombok.RequiredArgsConstructor;

/** Filolar (REQ-INV-05). */
@Service
@RequiredArgsConstructor
@Transactional
public class SquadronService {

    private final SquadronRepository squadronRepository;
    private final AirBaseRepository airBaseRepository;
    private final AircraftRepository aircraftRepository;

    @Transactional(readOnly = true)
    public List<SquadronResponse> list() {
        return squadronRepository.findAll(Sort.by("name")).stream().map(SquadronResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public SquadronResponse get(Long id) {
        return SquadronResponse.from(find(id));
    }

    public SquadronResponse create(SquadronRequest request) {
        Squadron squadron = new Squadron();
        apply(squadron, request);
        return SquadronResponse.from(squadronRepository.save(squadron));
    }

    public SquadronResponse update(Long id, SquadronRequest request) {
        Squadron squadron = find(id);
        apply(squadron, request);
        return SquadronResponse.from(squadron);
    }

    public void delete(Long id) {
        Squadron squadron = find(id);
        if (aircraftRepository.existsBySquadronId(id)) {
            throw new ConflictException("Bu filoya bağlı uçak olduğu için silinemez");
        }
        squadronRepository.delete(squadron);
    }

    private Squadron find(Long id) {
        return squadronRepository.findById(id).orElseThrow(() -> new NotFoundException("Filo bulunamadı"));
    }

    private void apply(Squadron squadron, SquadronRequest request) {
        AirBase base = airBaseRepository.findById(request.airBaseId())
            .orElseThrow(() -> new NotFoundException("Üs bulunamadı"));
        squadron.setName(request.name());
        squadron.setAirBase(base);
    }
}
