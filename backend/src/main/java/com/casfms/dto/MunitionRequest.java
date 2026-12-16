package com.casfms.dto;

import com.casfms.domain.MunitionCategory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Mühimmat ekleme/güncelleme (REQ-INV-01). */
public record MunitionRequest(
    @NotBlank(message = "Ad zorunludur")
    @Size(max = 100, message = "Ad en fazla 100 karakter olabilir")
    String name,

    @NotNull(message = "Kategori zorunludur")
    MunitionCategory category,

    @NotNull(message = "Ağırlık zorunludur")
    @Positive(message = "Ağırlık 0'dan büyük olmalıdır")
    Double weightLb,

    @NotNull(message = "Drag index zorunludur")
    @PositiveOrZero(message = "Drag index 0 veya daha büyük olmalıdır")
    Double dragIndex,

    @Size(max = 100, message = "Model dosyası adı en fazla 100 karakter olabilir")
    String modelFile
) {
    public MunitionRequest {
        name = name == null ? null : name.strip();
    }
}
