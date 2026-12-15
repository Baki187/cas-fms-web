package com.casfms.dto;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Tüm API hatalarının ortak biçimi: {"message": "..."}.
 * Validasyon hatalarında ayrıca alan bazlı mesajlar: {"message": "...", "errors": {"alan": "mesaj"}}.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(String message, Map<String, String> errors) {

    public ErrorResponse(String message) {
        this(message, Map.of());
    }
}
