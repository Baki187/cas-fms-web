package com.casfms.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** SAM tehdit konumu (REQ-MSN-06). Koordinat sınırları rota noktalarıyla aynıdır. */
public record ThreatSiteRequest(
    @NotNull(message = "Tehdit tipi zorunludur")
    Long threatTypeId,

    @NotNull(message = "Enlem zorunludur")
    @DecimalMin(value = "-90", message = "Enlem −90 ile 90 arasında olmalıdır")
    @DecimalMax(value = "90", message = "Enlem −90 ile 90 arasında olmalıdır")
    Double latitude,

    @NotNull(message = "Boylam zorunludur")
    @DecimalMin(value = "-180", message = "Boylam −180 ile 180 arasında olmalıdır")
    @DecimalMax(value = "180", message = "Boylam −180 ile 180 arasında olmalıdır")
    Double longitude
) {
}
