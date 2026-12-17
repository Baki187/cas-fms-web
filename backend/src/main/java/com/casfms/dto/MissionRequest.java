package com.casfms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Görev oluşturma ve güncelleme (REQ-MSN-01, REQ-MSN-02). Uçak ve pilot boş bırakılabilir. */
public record MissionRequest(
    @NotBlank(message = "Görev adı zorunludur")
    @Size(max = 100, message = "Görev adı en fazla 100 karakter olabilir")
    String name,

    Long aircraftId,

    Long pilotId,

    @NotNull(message = "Bekleme süresi zorunludur")
    @Min(value = 0, message = "Bekleme süresi 0–240 dakika olmalıdır")
    @Max(value = 240, message = "Bekleme süresi 0–240 dakika olmalıdır")
    Integer loiterMinutes
) {
    public MissionRequest {
        name = name == null ? null : name.strip();
    }
}
