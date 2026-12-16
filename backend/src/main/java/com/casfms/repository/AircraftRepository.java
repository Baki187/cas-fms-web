package com.casfms.repository;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.Aircraft;

public interface AircraftRepository extends JpaRepository<Aircraft, Long> {

    boolean existsByTailNumber(String tailNumber);

    boolean existsByTailNumberAndIdNot(String tailNumber, Long id);

    boolean existsByAircraftTypeId(Long aircraftTypeId);

    boolean existsBySquadronId(Long squadronId);

    @Override
    @EntityGraph(attributePaths = {"aircraftType", "squadron", "squadron.airBase"})
    List<Aircraft> findAll(Sort sort);
}
