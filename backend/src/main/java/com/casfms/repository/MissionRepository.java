package com.casfms.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.Mission;
import com.casfms.domain.MissionStatus;

public interface MissionRepository extends JpaRepository<Mission, Long> {

    List<Mission> findByPilotId(Long pilotId);

    List<Mission> findByPlannerId(Long plannerId);

    List<Mission> findByPlannerServiceNumberOrderByCreatedAtDescIdDesc(String serviceNumber);

    /** Pilotun görev listesi: yalnızca verilen durumlardaki kendi görevleri (REQ-FLOW-02). */
    List<Mission> findByPilotServiceNumberAndStatusInOrderByCreatedAtDescIdDesc(String serviceNumber,
                                                                              Collection<MissionStatus> statuses);

    boolean existsByAircraftId(Long aircraftId);
}
