package com.casfms.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.Aircraft;
import com.casfms.domain.Hardpoint;
import com.casfms.domain.Munition;
import com.casfms.domain.Mission;
import com.casfms.domain.MissionLoadout;
import com.casfms.dto.LoadoutItemRequest;
import com.casfms.dto.MissionDetailResponse;
import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.HardpointRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.MunitionRepository;

import lombok.RequiredArgsConstructor;

/** Görev yüklemesi (REQ-MSN-03). */
@Service
@RequiredArgsConstructor
@Transactional
public class MissionLoadoutService {

    private final MissionRepository missionRepository;
    private final HardpointRepository hardpointRepository;
    private final MunitionRepository munitionRepository;
    private final HardpointCompatibilityRepository compatibilityRepository;

    /**
     * Yükleme listesini tamamen değiştirir. Tüm kurallar kayıttan önce kontrol edilir; biri ihlal edilirse
     * hiçbir şey değişmez.
     */
    public MissionDetailResponse replace(Long missionId, List<LoadoutItemRequest> items, String serviceNumber) {
        Mission mission = MissionAccess.findEditable(missionRepository, missionId, serviceNumber);
        Aircraft aircraft = mission.getAircraft();
        if (aircraft == null) {
            throw new BusinessRuleException("Yükleme için önce göreve uçak atanmalıdır");
        }
        long aircraftTypeId = aircraft.getAircraftType().getId();

        List<MissionLoadout> loadouts = new ArrayList<>();
        for (LoadoutItemRequest item : items) {
            Hardpoint hardpoint = hardpointRepository.findById(item.hardpointId())
                .orElseThrow(() -> new NotFoundException("İstasyon bulunamadı"));
            Munition munition = munitionRepository.findById(item.munitionId())
                .orElseThrow(() -> new NotFoundException("Mühimmat bulunamadı"));
            boolean compatible = compatibilityRepository.existsByHardpointIdAndMunitionId(
                hardpoint.getId(), munition.getId());

            List<String> violations = LoadoutRules.stationViolations(hardpoint, munition, aircraftTypeId, compatible);
            if (!violations.isEmpty()) {
                throw new BusinessRuleException(violations.get(0));
            }
            MissionLoadout loadout = new MissionLoadout();
            loadout.setHardpoint(hardpoint);
            loadout.setMunition(munition);
            loadouts.add(loadout);
        }

        mission.getLoadouts().clear();
        missionRepository.flush(); // eski kayıtlar silinmeden aynı istasyon için yenisi eklenmez (unique kısıt)
        loadouts.forEach(mission::addLoadout);
        mission.touch();
        return MissionDetailResponse.from(missionRepository.save(mission));
    }
}
