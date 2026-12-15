package com.casfms.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.casfms.domain.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
