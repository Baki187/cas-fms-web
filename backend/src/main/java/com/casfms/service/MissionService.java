package com.casfms.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.casfms.domain.Aircraft;
import com.casfms.domain.Mission;
import com.casfms.domain.Role;
import com.casfms.domain.User;
import com.casfms.dto.MissionDetailResponse;
import com.casfms.dto.MissionRequest;
import com.casfms.dto.MissionSummaryResponse;
import com.casfms.exception.BusinessRuleException;
import com.casfms.exception.NotFoundException;
import com.casfms.repository.AircraftRepository;
import com.casfms.repository.MissionRepository;
import com.casfms.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/** Görev CRUD ve uçak/pilot ataması (REQ-MSN-01, REQ-MSN-02). */
@Service
@RequiredArgsConstructor
@Transactional
public class MissionService {

    private final MissionRepository missionRepository;
    private final UserRepository userRepository;
    private final AircraftRepository aircraftRepository;

    @Transactional(readOnly = true)
    public List<MissionSummaryResponse> list(String serviceNumber) {
        return missionRepository.findByPlannerServiceNumberOrderByCreatedAtDescIdDesc(serviceNumber).stream()
            .map(MissionSummaryResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public MissionDetailResponse get(Long id, String serviceNumber) {
        return MissionDetailResponse.from(MissionAccess.findOwned(missionRepository, id, serviceNumber));
    }

    public MissionDetailResponse create(MissionRequest request, String serviceNumber) {
        User planner = userRepository.findByServiceNumber(serviceNumber)
            .orElseThrow(() -> new NotFoundException("Kullanıcı bulunamadı"));
        Mission mission = new Mission();
        mission.setPlanner(planner);
        mission.setName(request.name());
        mission.setLoiterMinutes(request.loiterMinutes());
        mission.setAircraft(resolveAircraft(request.aircraftId()));
        mission.setPilot(resolvePilot(request.pilotId()));
        return MissionDetailResponse.from(missionRepository.save(mission));
    }

    /**
     * Uçak tipi değişirse yüklemeler silinir: istasyonlar tipe özgüdür (REQ-MSN-03).
     * Aynı tipte başka bir uçak seçilirse yükleme korunur.
     */
    public MissionDetailResponse update(Long id, MissionRequest request, String serviceNumber) {
        Mission mission = MissionAccess.findEditable(missionRepository, id, serviceNumber);
        Aircraft aircraft = resolveAircraft(request.aircraftId());
        User pilot = resolvePilot(request.pilotId());

        if (!sameAircraftType(mission.getAircraft(), aircraft) && !mission.getLoadouts().isEmpty()) {
            mission.getLoadouts().clear();
            missionRepository.flush(); // silme, aynı istasyona yeni yükleme eklenmeden önce işlensin
        }
        mission.setName(request.name());
        mission.setLoiterMinutes(request.loiterMinutes());
        mission.setAircraft(aircraft);
        mission.setPilot(pilot);
        mission.touch();
        return MissionDetailResponse.from(missionRepository.save(mission));
    }

    public void delete(Long id, String serviceNumber) {
        Mission mission = MissionAccess.findEditable(missionRepository, id, serviceNumber);
        missionRepository.delete(mission);
    }

    private Aircraft resolveAircraft(Long aircraftId) {
        if (aircraftId == null) {
            return null;
        }
        return aircraftRepository.findById(aircraftId)
            .orElseThrow(() -> new NotFoundException("Uçak bulunamadı"));
    }

    /** Pilot yalnızca PILOT rolünde ve askıda olmayan kullanıcı olabilir (REQ-MSN-02). */
    private User resolvePilot(Long pilotId) {
        if (pilotId == null) {
            return null;
        }
        User pilot = userRepository.findById(pilotId)
            .orElseThrow(() -> new NotFoundException("Kullanıcı bulunamadı"));
        if (pilot.getRole() != Role.PILOT || !pilot.isActive()) {
            throw new BusinessRuleException("Seçilen kullanıcı aktif bir pilot değil");
        }
        return pilot;
    }

    private static boolean sameAircraftType(Aircraft current, Aircraft next) {
        if (current == null || next == null) {
            return current == next;
        }
        return Objects.equals(current.getAircraftType().getId(), next.getAircraftType().getId());
    }
}
