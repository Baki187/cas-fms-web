package com.casfms.exception;

/** İstenen kayıt yok → 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
