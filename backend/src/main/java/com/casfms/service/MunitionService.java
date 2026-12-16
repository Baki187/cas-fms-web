package com.casfms.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.Munition;
import com.casfms.dto.MunitionRequest;
import com.casfms.dto.MunitionResponse;
import com.casfms.exception.ConflictException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.MissionLoadoutRepository;
import com.casfms.repository.MunitionRepository;

import lombok.RequiredArgsConstructor;

/** Mühimmat envanteri (REQ-INV-01). */
@Service
@RequiredArgsConstructor
@Transactional
public class MunitionService {

    private static final String DUPLICATE_NAME = "Bu adda bir mühimmat zaten var";

    private final MunitionRepository munitionRepository;
    private final HardpointCompatibilityRepository compatibilityRepository;
    private final MissionLoadoutRepository loadoutRepository;

    @Transactional(readOnly = true)
    public List<MunitionResponse> list() {
        return munitionRepository.findAll(Sort.by("name")).stream().map(MunitionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public MunitionResponse get(Long id) {
        return MunitionResponse.from(find(id));
    }

    public MunitionResponse create(MunitionRequest request) {
        if (munitionRepository.existsByName(request.name())) {
            throw new ConflictException(DUPLICATE_NAME);
        }
        Munition munition = new Munition();
        apply(munition, request);
        return MunitionResponse.from(munitionRepository.save(munition));
    }

    public MunitionResponse update(Long id, MunitionRequest request) {
        Munition munition = find(id);
        if (munitionRepository.existsByNameAndIdNot(request.name(), id)) {
            throw new ConflictException(DUPLICATE_NAME);
        }
        apply(munition, request);
        return MunitionResponse.from(munition);
    }

    /** Görevde kullanılan mühimmat silinemez; silinenin uyumluluk kayıtları da silinir. */
    public void delete(Long id) {
        Munition munition = find(id);
        if (loadoutRepository.existsByMunitionId(id)) {
            throw new ConflictException("Bu mühimmat bir görevde kullanıldığı için silinemez");
        }
        compatibilityRepository.deleteByMunitionId(id);
        munitionRepository.delete(munition);
    }

    private Munition find(Long id) {
        return munitionRepository.findById(id).orElseThrow(() -> new NotFoundException("Mühimmat bulunamadı"));
    }

    private void apply(Munition munition, MunitionRequest request) {
        munition.setName(request.name());
        munition.setCategory(request.category());
        munition.setWeightLb(request.weightLb());
        munition.setDragIndex(request.dragIndex());
        munition.setModelFile(request.modelFile());
    }
}
