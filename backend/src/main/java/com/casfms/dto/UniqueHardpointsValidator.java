package com.casfms.dto;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** {@link UniqueHardpoints} kontrolü: istasyon kimlikleri birbirinden farklı olmalıdır. */
public class UniqueHardpointsValidator implements ConstraintValidator<UniqueHardpoints, HasLoadoutItems> {

    @Override
    public boolean isValid(HasLoadoutItems request, ConstraintValidatorContext context) {
        if (request == null || request.items() == null) {
            return true; // eksik liste "zorunlu" kontrolüyle ayrıca yakalanır
        }
        Set<Long> seen = new HashSet<>();
        boolean unique = request.items().stream()
            .filter(Objects::nonNull)
            .map(LoadoutItemRequest::hardpointId)
            .filter(Objects::nonNull)
            .allMatch(seen::add);
        if (unique) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
            .addPropertyNode("items")
            .addConstraintViolation();
        return false;
    }
}
