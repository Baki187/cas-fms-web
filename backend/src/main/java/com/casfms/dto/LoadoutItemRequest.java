package com.casfms.dto;

import jakarta.validation.constraints.NotNull;

/** Bir istasyona bir mühimmat (REQ-MSN-03). */
public record LoadoutItemRequest(
    @NotNull(message = "İstasyon zorunludur")
    Long hardpointId,

    @NotNull(message = "Mühimmat zorunludur")
    Long munitionId
) {
}
