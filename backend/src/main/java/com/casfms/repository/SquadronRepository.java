package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.Squadron;

public interface SquadronRepository extends JpaRepository<Squadron, Long> {
}
