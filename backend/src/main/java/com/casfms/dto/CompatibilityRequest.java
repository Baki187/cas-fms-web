package com.casfms.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

/** İstasyonun uyumlu mühimmat listesi; gönderilen liste eskisinin tamamen yerine geçer (REQ-INV-02). */
public record CompatibilityRequest(
    @NotNull(message = "Mühimmat listesi zorunludur")
    List<@NotNull(message = "Mühimmat kimliği boş olamaz") Long> munitionIds
) {
}
