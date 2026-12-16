package com.casfms.dto;

import jakarta.validation.constraints.NotNull;

/** Askıya alma (false) / etkinleştirme (true) (REQ-USER-03). */
public record StatusChangeRequest(@NotNull(message = "Durum zorunludur") Boolean active) {
}
