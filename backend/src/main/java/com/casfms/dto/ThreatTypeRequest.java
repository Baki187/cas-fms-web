package com.casfms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** SAM tehdit tipi (REQ-INV-06). */
public record ThreatTypeRequest(
    @NotBlank(message = "Ad zorunludur")
    @Size(max = 50, message = "Ad en fazla 50 karakter olabilir")
    String name,

    @NotNull(message = "Angajman yarıçapı zorunludur")
    @Positive(message = "Angajman yarıçapı 0'dan büyük olmalıdır")
    Double engagementRadiusNm
) {
    public ThreatTypeRequest {
        name = name == null ? null : name.strip();
    }
}
