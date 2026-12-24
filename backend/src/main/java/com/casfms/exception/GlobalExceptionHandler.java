package com.casfms.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.casfms.dto.ErrorResponse;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;

/**
 * Tüm API hatalarını tek biçime çevirir: {"status", "message", "fieldErrors"}.
 *
 * ResponseEntityExceptionHandler'dan türetilir ki Spring MVC'nin kendi hataları (bozuk JSON, bilinmeyen adres,
 * desteklenmeyen metot ...) doğru HTTP kodunu korusun ve "beklenmeyen hata" yakalayıcısına düşmesin.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String INVALID_REQUEST = "Geçersiz istek";
    private static final String UNEXPECTED = "Beklenmeyen bir hata oluştu";

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflict(ConflictException ex) {
        return error(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenException ex) {
        return error(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ErrorResponse> handleBusinessRule(BusinessRuleException ex) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    /** Kuralı isteğin başka bir parçasına bağlı alan hatası → Bean Validation ile aynı biçim. */
    @ExceptionHandler(InvalidFieldException.class)
    public ResponseEntity<ErrorResponse> handleInvalidField(InvalidFieldException ex) {
        return ResponseEntity.badRequest()
            .body(new ErrorResponse(400, INVALID_REQUEST, Map.of(ex.getField(), ex.getMessage())));
    }

    /** Bakım modunda giriş → 503 (REQ-SYS-02). Diğer çağrılar için bkz. MaintenanceModeFilter. */
    @ExceptionHandler(MaintenanceException.class)
    public ResponseEntity<ErrorResponse> handleMaintenance(MaintenanceException ex) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    /** Yedek: servis kontrollerinden kaçan veritabanı kısıtı ihlali (örn. eşzamanlı istek). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Veritabanı kısıtı ihlali", ex);
        return error(HttpStatus.CONFLICT, "Kayıt başka verilerle çakışıyor");
    }

    /** Yanlış sicil no veya parola → 401. Hangisinin yanlış olduğu söylenmez (REQ-AUTH-01). */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        return error(HttpStatus.UNAUTHORIZED, "Sicil numarası veya parola hatalı");
    }

    /** Askıdaki hesap (doğru parolayla) → 403 (REQ-AUTH-02). */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse> handleDisabled(DisabledException ex) {
        return error(HttpStatus.FORBIDDEN, "Hesap askıya alınmış");
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException ex) {
        return error(HttpStatus.UNAUTHORIZED, "Oturum açmanız gerekiyor");
    }

    /** Metot düzeyi yetki kontrolleri (URL kuralları için bkz. JsonSecurityErrorHandler). */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return error(HttpStatus.FORBIDDEN, "Bu işlem için yetkiniz yok");
    }

    /** Stack trace dışarı verilmez, yalnızca loglanır. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error(UNEXPECTED, ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED);
    }

    /** Bean Validation hataları → 400 + alan bazlı mesajlar. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
            .forEach(error -> fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new ErrorResponse(400, INVALID_REQUEST, fieldErrors));
    }

    /** Okunamayan gövde → 400. Hatalı tipte bir alan (örn. bilinmeyen rol) varsa adı fieldErrors'a yazılır. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        if (ex.getCause() instanceof InvalidFormatException cause && !cause.getPath().isEmpty()) {
            String field = cause.getPath().get(0).getFieldName();
            if (field != null) {
                fieldErrors.put(field, "Geçersiz değer");
            }
        }
        return ResponseEntity.badRequest().body(new ErrorResponse(400, INVALID_REQUEST, fieldErrors));
    }

    /** Spring MVC'nin diğer tüm hataları buradan geçer. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String message = switch (status.value()) {
            case 404 -> "Kaynak bulunamadı";
            case 405 -> "Bu adres için istek yöntemi desteklenmiyor";
            case 415 -> "İçerik türü desteklenmiyor";
            default -> status.is4xxClientError() ? INVALID_REQUEST : UNEXPECTED;
        };
        if (status.is5xxServerError()) {
            log.error(UNEXPECTED, ex);
        }
        return ResponseEntity.status(status).headers(headers).body(new ErrorResponse(status.value(), message));
    }

    private ResponseEntity<ErrorResponse> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), message));
    }
}
