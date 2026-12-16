package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.AircraftType;

public interface AircraftTypeRepository extends JpaRepository<AircraftType, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}
