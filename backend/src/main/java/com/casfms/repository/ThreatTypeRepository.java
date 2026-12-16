package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.ThreatType;

public interface ThreatTypeRepository extends JpaRepository<ThreatType, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}
