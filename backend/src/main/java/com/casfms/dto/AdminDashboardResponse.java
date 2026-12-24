package com.casfms.dto;

import java.util.List;

/** Yönetici panosu (REQ-DASH-02). */
public record AdminDashboardResponse(
    long aircraftTypeCount,
    long aircraftCount,
    long munitionCount,
    long zoneTypeCount,
    /** Hiç uyumlu yükü tanımlanmamış istasyonlar. */
    long stationsWithoutMunitionCount,
    List<AuditLogResponse> recentAuditLogs
) {
}
