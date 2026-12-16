package com.casfms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Filo; bir üsse bağlıdır (REQ-INV-05). */
public record SquadronRequest(
    @NotBlank(message = "Ad zorunludur")
    @Size(max = 100, message = "Ad en fazla 100 karakter olabilir")
    String name,

    @NotNull(message = "Üs zorunludur")
    Long airBaseId
) {
    public SquadronRequest {
        name = name == null ? null : name.strip();
    }
}
