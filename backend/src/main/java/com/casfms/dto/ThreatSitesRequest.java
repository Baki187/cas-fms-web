package com.casfms.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Tehdit konumlarının tamamı; gönderilen liste mevcut olanın yerine geçer (REQ-MSN-06). */
public record ThreatSitesRequest(
    @NotNull(message = "Tehdit listesi zorunludur")
    @Valid
    List<@NotNull(message = "Liste elemanı boş olamaz") ThreatSiteRequest> sites
) {
}
