package com.casfms.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.Hardpoint;

public interface HardpointRepository extends JpaRepository<Hardpoint, Long> {

    List<Hardpoint> findByAircraftTypeIdOrderByStationNo(Long aircraftTypeId);
}
