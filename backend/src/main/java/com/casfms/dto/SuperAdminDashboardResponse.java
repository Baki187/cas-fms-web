package com.casfms.dto;

import java.util.List;

import com.casfms.domain.Role;

/** Süper yönetici panosu (REQ-DASH-02). userCounts dört rolün hepsini, yetki sırasıyla içerir. */
public record SuperAdminDashboardResponse(
    List<UserCount> userCounts,
    boolean maintenanceMode,
    boolean announcementActive,
    String announcementText,
    List<AuditLogResponse> recentAuditLogs
) {

    public record UserCount(Role role, long active, long suspended) {
    }
}
