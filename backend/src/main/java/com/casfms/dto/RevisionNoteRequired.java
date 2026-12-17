package com.casfms.dto;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * REVISION kararında gerekçe notu zorunludur: boşluklar kırpıldıktan sonra en az 10 karakter (REQ-FLOW-03).
 * Sınıf düzeyinde (karar alanına bakar); hata "note" alanına yazılır → 400.
 */
@Target(TYPE)
@Retention(RUNTIME)
@Constraint(validatedBy = RevisionNoteRequiredValidator.class)
public @interface RevisionNoteRequired {

    String message() default "Revizyon gerekçesi en az 10 karakter olmalıdır";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
