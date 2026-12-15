package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.Munition;

public interface MunitionRepository extends JpaRepository<Munition, Long> {
}
