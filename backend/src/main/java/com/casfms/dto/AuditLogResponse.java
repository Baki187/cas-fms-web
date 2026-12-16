package com.casfms.dto;

import java.time.LocalDateTime;

import com.casfms.domain.AuditLog;
import com.casfms.domain.User;

/** Denetim kaydı: kim (actor), kimin (target), eski değer, yeni değer, zaman. */
public record AuditLogResponse(Long id, String action,
                               String actorServiceNumber, String actorFullName,
                               Long targetUserId, String targetServiceNumber, String targetFullName,
                               String oldValue, String newValue, LocalDateTime createdAt) {

    public static AuditLogResponse from(AuditLog log) {
        User actor = log.getActor();
        User target = log.getTargetUser();
        return new AuditLogResponse(log.getId(), log.getAction(),
            actor.getServiceNumber(), actor.getFullName(),
            target == null ? null : target.getId(),
            target == null ? null : target.getServiceNumber(),
            target == null ? null : target.getFullName(),
            log.getOldValue(), log.getNewValue(), log.getCreatedAt());
    }
}
