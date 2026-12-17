package com.casfms.exception;

/** Kaynak var ama bu kullanıcının erişim yetkisi yok → 403 (örn. başkasının görevi). */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
