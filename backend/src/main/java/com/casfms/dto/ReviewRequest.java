package com.casfms.dto;

import com.casfms.domain.ReviewDecision;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Pilotun kararı (REQ-FLOW-03). Not APPROVE'da isteğe bağlı, REVISION'da zorunludur
 * (kırpıldıktan sonra en az 10 karakter, bkz. {@link RevisionNoteRequired}). Her iki kararda en fazla 500 karakter.
 */
@RevisionNoteRequired
public record ReviewRequest(
    @NotNull(message = "Karar zorunludur")
    ReviewDecision decision,

    @Size(max = 500, message = "Not en fazla 500 karakter olabilir")
    String note
) {

    /** Kaydedilecek not: kırpılmış; boşsa null. */
    public String trimmedNote() {
        return note == null || note.isBlank() ? null : note.strip();
    }
}
