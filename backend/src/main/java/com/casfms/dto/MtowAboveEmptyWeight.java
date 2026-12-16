package com.casfms.dto;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/** MTOW > boş ağırlık (REQ-INV-03). İki alanı karşılaştırdığı için sınıf düzeyinde; hata mtowLb alanına yazılır. */
@Target(TYPE)
@Retention(RUNTIME)
@Constraint(validatedBy = MtowAboveEmptyWeightValidator.class)
public @interface MtowAboveEmptyWeight {

    String message() default "Azami kalkış ağırlığı boş ağırlıktan büyük olmalıdır";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
