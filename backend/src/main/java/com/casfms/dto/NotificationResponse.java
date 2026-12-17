package com.casfms.dto;

import java.time.LocalDateTime;

import com.casfms.domain.Notification;

/** Bildirim (REQ-NOTIF-01). missionId, bildirimden göreve gitmek içindir; görev silindiyse bildirim de silinir. */
public record NotificationResponse(
    Long id,
    Long missionId,
    String message,
    boolean read,
    LocalDateTime createdAt
) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getMission() == null ? null : n.getMission().getId(),
            n.getMessage(), n.isRead(), n.getCreatedAt());
    }
}
