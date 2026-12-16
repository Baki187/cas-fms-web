package com.casfms.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.Mission;

public interface MissionRepository extends JpaRepository<Mission, Long> {

    List<Mission> findByPilotId(Long pilotId);

    List<Mission> findByPlannerId(Long plannerId);

    boolean existsByAircraftId(Long aircraftId);
}
