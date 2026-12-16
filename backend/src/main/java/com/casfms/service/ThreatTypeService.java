package com.casfms.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.ThreatType;
import com.casfms.dto.ThreatTypeRequest;
import com.casfms.dto.ThreatTypeResponse;
import com.casfms.exception.ConflictException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.ThreatSiteRepository;
import com.casfms.repository.ThreatTypeRepository;

import lombok.RequiredArgsConstructor;

/** SAM tehdit tipi kütüphanesi (REQ-INV-06). */
@Service
@RequiredArgsConstructor
@Transactional
public class ThreatTypeService {

    private static final String DUPLICATE_NAME = "Bu adda bir tehdit tipi zaten var";

    private final ThreatTypeRepository threatTypeRepository;
    private final ThreatSiteRepository threatSiteRepository;

    @Transactional(readOnly = true)
    public List<ThreatTypeResponse> list() {
        return threatTypeRepository.findAll(Sort.by("name")).stream().map(ThreatTypeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ThreatTypeResponse get(Long id) {
        return ThreatTypeResponse.from(find(id));
    }

    public ThreatTypeResponse create(ThreatTypeRequest request) {
        if (threatTypeRepository.existsByName(request.name())) {
            throw new ConflictException(DUPLICATE_NAME);
        }
        ThreatType type = new ThreatType();
        apply(type, request);
        return ThreatTypeResponse.from(threatTypeRepository.save(type));
    }

    public ThreatTypeResponse update(Long id, ThreatTypeRequest request) {
        ThreatType type = find(id);
        if (threatTypeRepository.existsByNameAndIdNot(request.name(), id)) {
            throw new ConflictException(DUPLICATE_NAME);
        }
        apply(type, request);
        return ThreatTypeResponse.from(type);
    }

    public void delete(Long id) {
        ThreatType type = find(id);
        if (threatSiteRepository.existsByThreatTypeId(id)) {
            throw new ConflictException("Bu tehdit tipi bir görevde kullanıldığı için silinemez");
        }
        threatTypeRepository.delete(type);
    }

    private ThreatType find(Long id) {
        return threatTypeRepository.findById(id).orElseThrow(() -> new NotFoundException("Tehdit tipi bulunamadı"));
    }

    private void apply(ThreatType type, ThreatTypeRequest request) {
        type.setName(request.name());
        type.setEngagementRadiusNm(request.engagementRadiusNm());
    }
}
