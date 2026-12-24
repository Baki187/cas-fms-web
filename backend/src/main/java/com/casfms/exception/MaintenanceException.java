package com.casfms.exception;

/** Bakım modu açık ve kullanıcı SUPER_ADMIN değil → 503 (REQ-SYS-02). */
public class MaintenanceException extends RuntimeException {

    public static final String MESSAGE = "Sistem bakımda. Lütfen daha sonra tekrar deneyin.";

    public MaintenanceException() {
        super(MESSAGE);
    }
}
