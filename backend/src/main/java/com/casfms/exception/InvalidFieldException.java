package com.casfms.exception;

import lombok.Getter;

/** Bean Validation ile ifade edilemeyen alan hatası (örn. kuralı ayar anahtarına bağlı değer) → 400 + fieldErrors. */
@Getter
public class InvalidFieldException extends RuntimeException {

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }
}
