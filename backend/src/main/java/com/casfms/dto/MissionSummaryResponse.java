package com.casfms.dto;

import java.time.LocalDateTime;

import com.casfms.domain.Mission;
import com.casfms.domain.MissionStatus;

/** Görev listesi satırı. */
public record MissionSummaryResponse(
    Long id,
    String name,
    MissionStatus status,
    String aircraftTailNumber,
    String pilotName,
    int loiterMinutes,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

    public static MissionSummaryResponse from(Mission m) {
        return new MissionSummaryResponse(m.getId(), m.getName(), m.getStatus(),
            m.getAircraft() == null ? null : m.getAircraft().getTailNumber(),
            m.getPilot() == null ? null : m.getPilot().getFullName(),
            m.getLoiterMinutes(), m.getCreatedAt(), m.getUpdatedAt());
    }
}
