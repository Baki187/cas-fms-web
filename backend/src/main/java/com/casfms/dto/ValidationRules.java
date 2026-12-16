package com.casfms.dto;

/** Birden fazla DTO'da kullanılan doğrulama kuralları tek yerde. */
public final class ValidationRules {

    /** Boş metni de kabul eder; "zorunlu" kontrolü @NotBlank ile ayrıca yapılır (REQ-AUTH-01). */
    public static final String SERVICE_NUMBER_REGEX = "(\\d{6,10})?";
    public static final String SERVICE_NUMBER_REQUIRED = "Sicil numarası zorunludur";
    public static final String SERVICE_NUMBER_FORMAT = "Sicil numarası 6–10 haneli rakamlardan oluşmalıdır";

    private ValidationRules() {
    }
}
