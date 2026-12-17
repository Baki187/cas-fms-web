package com.casfms.dto;

import com.casfms.domain.WaypointType;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** Rota noktası (REQ-MSN-05). Koordinat sınırları dahildir: enlem −90..90, boylam −180..180. */
public record WaypointRequest(
    @NotNull(message = "Nokta tipi zorunludur")
    WaypointType type,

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
