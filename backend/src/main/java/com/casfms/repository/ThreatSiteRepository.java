package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.ThreatSite;

public interface ThreatSiteRepository extends JpaRepository<ThreatSite, Long> {

    boolean existsByThreatTypeId(Long threatTypeId);
}
