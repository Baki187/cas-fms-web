package com.casfms.dto;

import java.util.Map;

/**
 * Tüm API hatalarının ortak biçimi: {"status": 409, "message": "...", "fieldErrors": {"alan": "mesaj"}}.
 * fieldErrors yalnızca alan bazlı hatalarda doludur; diğerlerinde boş nesnedir.
 */
public record ErrorResponse(int status, String message, Map<String, String> fieldErrors) {

    public ErrorResponse(int status, String message) {
        this(status, message, Map.of());
    }
}
