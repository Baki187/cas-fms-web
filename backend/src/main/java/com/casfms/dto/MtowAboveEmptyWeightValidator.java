package com.casfms.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class MtowAboveEmptyWeightValidator
        implements ConstraintValidator<MtowAboveEmptyWeight, AircraftTypeRequest> {

    @Override
    public boolean isValid(AircraftTypeRequest request, ConstraintValidatorContext context) {
        // Boş alanlar @NotNull ile ayrıca yakalanır
        if (request.mtowLb() == null || request.emptyWeightLb() == null
                || request.mtowLb() > request.emptyWeightLb()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
            .addPropertyNode("mtowLb")
            .addConstraintViolation();
        return false;
    }
}
