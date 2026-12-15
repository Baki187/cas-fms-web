package com.casfms.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.casfms.dto.ErrorResponse;

/** Controller'lardan çıkan hataları {"message": "..."} biçiminde JSON'a çevirir. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Bean Validation hataları → 400 + alan bazlı mesajlar. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
            .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ErrorResponse("Geçersiz istek", errors));
    }

    /** Yanlış sicil no veya parola → 401. Hangisinin yanlış olduğu söylenmez (REQ-AUTH-01). */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(new ErrorResponse("Sicil numarası veya parola hatalı"));
    }

    /** Askıdaki hesap (doğru parolayla) → 403 (REQ-AUTH-02). */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse> handleDisabled(DisabledException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(new ErrorResponse("Hesap askıya alınmış"));
    }
}
