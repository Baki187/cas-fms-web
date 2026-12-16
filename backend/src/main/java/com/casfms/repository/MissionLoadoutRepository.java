package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.MissionLoadout;

public interface MissionLoadoutRepository extends JpaRepository<MissionLoadout, Long> {

    boolean existsByMunitionId(Long munitionId);

    boolean existsByHardpointId(Long hardpointId);

    boolean existsByHardpointAircraftTypeId(Long aircraftTypeId);
}
