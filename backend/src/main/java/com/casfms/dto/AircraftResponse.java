package com.casfms.dto;

import com.casfms.domain.Aircraft;
import com.casfms.domain.Squadron;

public record AircraftResponse(Long id, String tailNumber,
                               Long aircraftTypeId, String aircraftTypeName,
                               Long squadronId, String squadronName,
                               Long airBaseId, String airBaseName) {

    public static AircraftResponse from(Aircraft a) {
        Squadron squadron = a.getSquadron();
        return new AircraftResponse(a.getId(), a.getTailNumber(),
            a.getAircraftType().getId(), a.getAircraftType().getName(),
            squadron.getId(), squadron.getName(),
            squadron.getAirBase().getId(), squadron.getAirBase().getName());
    }
}
