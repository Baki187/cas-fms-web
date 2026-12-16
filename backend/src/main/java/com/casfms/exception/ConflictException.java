package com.casfms.exception;

/** Mevcut veriyle çakışma (benzersizlik, bağlı kayıt) → 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
