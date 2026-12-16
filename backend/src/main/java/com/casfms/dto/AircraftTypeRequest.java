package com.casfms.dto;

import com.casfms.domain.AircraftCategory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Uçak tipi ve performans verisi (REQ-INV-03). */
@MtowAboveEmptyWeight
public record AircraftTypeRequest(
    @NotBlank(message = "Ad zorunludur")
    @Size(max = 100, message = "Ad en fazla 100 karakter olabilir")
    String name,

    @NotNull(message = "Kategori zorunludur")
    AircraftCategory category,

    @NotNull(message = "Boş ağırlık zorunludur")
    @Positive(message = "Boş ağırlık 0'dan büyük olmalıdır")
    Double emptyWeightLb,

    @NotNull(message = "Azami kalkış ağırlığı zorunludur")
    @Positive(message = "Azami kalkış ağırlığı 0'dan büyük olmalıdır")
    Double mtowLb,

    @NotNull(message = "İç yakıt kapasitesi zorunludur")
    @Positive(message = "İç yakıt kapasitesi 0'dan büyük olmalıdır")
    Double internalFuelLb,

    @NotNull(message = "Taban yakıt akışı zorunludur")
    @Positive(message = "Taban yakıt akışı 0'dan büyük olmalıdır")
    Double baseFuelFlowLbPerHr,

    @NotNull(message = "Seyir hızı zorunludur")
    @Positive(message = "Seyir hızı 0'dan büyük olmalıdır")
    Double cruiseSpeedKt,

    @Size(max = 100, message = "Model dosyası adı en fazla 100 karakter olabilir")
    String modelFile
) {
    public AircraftTypeRequest {
        name = name == null ? null : name.strip();
    }
}
