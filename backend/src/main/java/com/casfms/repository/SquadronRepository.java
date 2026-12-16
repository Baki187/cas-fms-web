package com.casfms.repository;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.Squadron;

public interface SquadronRepository extends JpaRepository<Squadron, Long> {

    boolean existsByAirBaseId(Long airBaseId);

    @Override
    @EntityGraph(attributePaths = "airBase")
    List<Squadron> findAll(Sort sort);
}
