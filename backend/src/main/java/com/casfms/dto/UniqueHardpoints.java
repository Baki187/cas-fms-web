package com.casfms.dto;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Aynı istasyon istekte iki kez geçemez (REQ-MSN-03). Sınıf düzeyinde; hata "items" alanına yazılır → 400.
 */
@Target(TYPE)
@Retention(RUNTIME)
@Constraint(validatedBy = UniqueHardpointsValidator.class)
public @interface UniqueHardpoints {

    String message() default "Aynı istasyon birden fazla kez seçilemez";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
