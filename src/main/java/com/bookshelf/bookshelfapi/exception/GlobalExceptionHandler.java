package com.bookshelf.bookshelfapi.exception;

import com.bookshelf.bookshelfapi.i18n.Messages;
import com.bookshelf.bookshelfapi.logging.LogSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// Error titles and messages are translated into the language chosen for the request
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final Messages messages;

    public GlobalExceptionHandler(Messages messages) {
        this.messages = messages;
    }

    // Handle validation errors; field messages were already translated by the validator
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException ex, Locale locale) {
        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now().toString());
        response.put("status", 400);
        response.put("error", messages.get("error.validation", locale));

        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(err ->
                fieldErrors.put(err.getField(), err.getDefaultMessage())
        );
        response.put("errors", fieldErrors);
        log.warn("Validation failed for fields {}", LogSupport.safe(fieldErrors.keySet()));

        return ResponseEntity.badRequest().body(response);
    }

    // Handle "not found" errors
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(
            ResourceNotFoundException ex, Locale locale) {
        log.warn("Resource not found: {}", LogSupport.safe(describe(ex)));
        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now().toString());
        response.put("status", 404);
        response.put("error", messages.get("error.notFound", locale));
        response.put("message", translate(ex, locale));

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(InvalidFileException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidFile(InvalidFileException ex, Locale locale) {
        return localized(HttpStatus.BAD_REQUEST, "error.invalidFile", ex, locale);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleMaxUploadSize(MaxUploadSizeExceededException ex, Locale locale) {
        return buildResponse(HttpStatus.CONTENT_TOO_LARGE, "error.fileTooLarge",
                messages.get("error.fileTooLarge.detail", locale), locale);
    }

    // Thrown when ?sort= refers to a field that doesn't exist on the entity
    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidSort(PropertyReferenceException ex, Locale locale) {
        return buildResponse(HttpStatus.BAD_REQUEST, "error.invalidSort",
                messages.get("error.invalidSort.detail", locale, ex.getPropertyName()), locale);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicate(DuplicateResourceException ex, Locale locale) {
        return localized(HttpStatus.CONFLICT, "error.conflict", ex, locale);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessRule(BusinessRuleException ex, Locale locale) {
        return localized(HttpStatus.CONFLICT, "error.conflict", ex, locale);
    }

    // e.g. ?status=LATE or ?categoryId=abc
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex, Locale locale) {
        return buildResponse(HttpStatus.BAD_REQUEST, "error.invalidParameter",
                messages.get("error.invalidParameter.detail", locale, ex.getValue(), ex.getName()), locale);
    }

    // Bad PATCH field names or values from BookService.patchBook
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex, Locale locale) {
        String message = ex instanceof InvalidFieldException field
                ? messages.get(field.getMessageKey(), locale, field.getArgs())
                : ex.getMessage();
        return buildResponse(HttpStatus.BAD_REQUEST, "error.badRequest", message, locale);
    }

    // Broken JSON, or a value of the wrong type in the body (e.g. "copiesAvailable": "abc")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException ex, Locale locale) {
        return buildResponse(HttpStatus.BAD_REQUEST, "error.malformed",
                messages.get("error.malformed.detail", locale), locale);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex, Locale locale) {
        return buildResponse(HttpStatus.FORBIDDEN, "error.forbidden",
                messages.get("error.forbidden.detail", locale), locale);
    }

    // Catch everything else; details go to the server log, not to the client
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntime(RuntimeException ex, Locale locale) {
        log.error("Unexpected error: {}", LogSupport.safe(ex.getMessage()), ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "error.internal",
                messages.get("error.internal.detail", locale), locale);
    }

    private ResponseEntity<Map<String, Object>> localized(HttpStatus status, String errorKey,
                                                            LocalizedException ex, Locale locale) {
        log.warn("{} ({}): {}", errorKey, status.value(), LogSupport.safe(describe(ex)));
        return body(status, errorKey, translate(ex, locale), locale);
    }

    private String translate(LocalizedException ex, Locale locale) {
        return messages.get(ex.getMessageKey(), locale, ex.getArgs());
    }

    // Logs keep the message key and arguments rather than the translated text
    private static String describe(LocalizedException ex) {
        return ex.getMessageKey() + " " + java.util.Arrays.toString(ex.getArgs());
    }

    private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String errorKey, String message,
                                                                Locale locale) {
        if (!status.is5xxServerError()) {
            log.warn("{} ({}): {}", errorKey, status.value(), LogSupport.safe(message));
        }
        return body(status, errorKey, message, locale);
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String errorKey, String message,
                                                       Locale locale) {
        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now().toString());
        response.put("status", status.value());
        response.put("error", messages.get(errorKey, locale));
        response.put("message", message);
        return ResponseEntity.status(status).body(response);
    }
}
