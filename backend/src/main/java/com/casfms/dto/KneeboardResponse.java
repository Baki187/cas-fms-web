package com.casfms.dto;

import java.time.LocalDateTime;

import com.casfms.domain.Aircraft;
import com.casfms.domain.FuelCalculation;
import com.casfms.domain.Mission;

/** Uçuş kartı listesi satırı (REQ-KNEE-02); yakıt eşikleri görevin son hesabındandır. */
public record KneeboardResponse(
    Long missionId,
    String missionName,
    String aircraftTailNumber,
    String aircraftTypeName,
    LocalDateTime approvedAt,
    Double bingoFuelLb,
    Double jokerFuelLb
) {

    /** calculation ve approvedAt yoksa ilgili alanlar null. */
    public static KneeboardResponse from(Mission m, LocalDateTime approvedAt, FuelCalculation calculation) {
        Aircraft aircraft = m.getAircraft();
        return new KneeboardResponse(m.getId(), m.getName(),
            aircraft == null ? null : aircraft.getTailNumber(),
            aircraft == null ? null : aircraft.getAircraftType().getName(),
            approvedAt,
            calculation == null ? null : calculation.getBingoFuelLb(),
            calculation == null ? null : calculation.getJokerFuelLb());
    }
}
