package com.casfms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Uçak (kuyruk no) (REQ-INV-05). */
public record AircraftRequest(
    @NotBlank(message = "Kuyruk numarası zorunludur")
    @Size(max = 20, message = "Kuyruk numarası en fazla 20 karakter olabilir")
    String tailNumber,

    @NotNull(message = "Uçak tipi zorunludur")
    Long aircraftTypeId,

    @NotNull(message = "Filo zorunludur")
    Long squadronId
) {
    public AircraftRequest {
        tailNumber = tailNumber == null ? null : tailNumber.strip();
    }
}
