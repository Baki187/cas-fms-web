package com.casfms.dto;

import com.casfms.domain.ReviewDecision;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** {@link RevisionNoteRequired} kontrolü. */
public class RevisionNoteRequiredValidator implements ConstraintValidator<RevisionNoteRequired, ReviewRequest> {

    /** Revizyon gerekçesinin kırpılmış hâlinin en az uzunluğu (REQ-FLOW-03). */
    public static final int MIN_REVISION_NOTE_LENGTH = 10;

    @Override
    public boolean isValid(ReviewRequest request, ConstraintValidatorContext context) {
        if (request == null || request.decision() != ReviewDecision.REVISION) {
            return true; // eksik karar "zorunlu" kontrolüyle ayrıca yakalanır; APPROVE'da not isteğe bağlı
        }
        String note = request.note();
        if (note != null && note.strip().length() >= MIN_REVISION_NOTE_LENGTH) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
            .addPropertyNode("note")
            .addConstraintViolation();
        return false;
    }
}
