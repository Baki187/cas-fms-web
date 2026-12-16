package com.casfms.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Üs (REQ-INV-05). */
public record AirBaseRequest(
    @NotBlank(message = "Ad zorunludur")
    @Size(max = 100, message = "Ad en fazla 100 karakter olabilir")
    String name,

    @NotNull(message = "ICAO kodu zorunludur")
    @Pattern(regexp = "[A-Z]{4}", message = "ICAO kodu 4 büyük harf olmalıdır")
    String icaoCode,

    @NotNull(message = "Enlem zorunludur")
    @DecimalMin(value = "-90", message = "Enlem -90 ile 90 arasında olmalıdır")
    @DecimalMax(value = "90", message = "Enlem -90 ile 90 arasında olmalıdır")
    Double latitude,

    @NotNull(message = "Boylam zorunludur")
    @DecimalMin(value = "-180", message = "Boylam -180 ile 180 arasında olmalıdır")
    @DecimalMax(value = "180", message = "Boylam -180 ile 180 arasında olmalıdır")
    Double longitude
) {
    public AirBaseRequest {
        name = name == null ? null : name.strip();
    }
}
