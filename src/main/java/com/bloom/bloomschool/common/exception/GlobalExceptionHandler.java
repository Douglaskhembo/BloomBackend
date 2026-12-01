package com.bloom.bloomschool.common.exception;

import com.bloom.bloomschool.common.dto.ApiResponse;
import com.bloom.bloomschool.student.exceptions.BadRequestException;
import com.bloom.bloomschool.student.exceptions.ResourceNotFoundException;
import jakarta.persistence.EntityExistsException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Turns every exception thrown by a controller into the standard ApiResponse error body
 * ({"success": false, "message": "...", "data": {field: problem}}) with a meaningful HTTP status,
 * so API clients can see what to fix instead of an empty response.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Pattern NOT_NULL_COLUMN = Pattern.compile("null value in column \"([^\"]+)\"");
    private static final Pattern UNIQUE_KEY = Pattern.compile("Key \\(([^)]+)\\)=\\(([^)]*)\\) already exists");
    private static final Pattern REFERENCED_BY = Pattern.compile("is still referenced from table \"([^\"]+)\"");
    private static final Pattern MISSING_REFERENCE = Pattern.compile("Key \\(([^)]+)\\)=\\(([^)]*)\\) is not present");

    // ---- Request problems: the client sent something we can't accept (400) ----

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errors.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ex.getBindingResult().getGlobalErrors()
                .forEach(e -> errors.putIfAbsent(e.getObjectName(), e.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Validation failed: " + String.join(", ", errors.values()), errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleConstraintViolation(ConstraintViolationException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v -> errors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return build(HttpStatus.BAD_REQUEST, "Validation failed: " + String.join(", ", errors.values()), errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleUnreadableBody(HttpMessageNotReadableException ex) {
        DatabindException cause = findCause(ex, DatabindException.class);

        if (cause instanceof InvalidFormatException ife) {
            String field = fieldPath(ife);
            Class<?> target = ife.getTargetType();
            String problem = "Invalid value '" + ife.getValue() + "'";
            if (target != null && target.isEnum()) {
                problem += ". Allowed values: " + Arrays.stream(target.getEnumConstants())
                        .map(Object::toString).collect(Collectors.joining(", "));
            } else if (target != null) {
                problem += ", expected " + describeType(target);
            }
            return build(HttpStatus.BAD_REQUEST, field + ": " + problem, Map.of(field, problem));
        }

        if (cause != null && !cause.getPath().isEmpty()) {
            String field = fieldPath(cause);
            String problem = "Invalid value or type";
            return build(HttpStatus.BAD_REQUEST, field + ": " + problem, Map.of(field, problem));
        }

        String message = ex.getMessage() != null && ex.getMessage().contains("Required request body is missing")
                ? "Request body is missing"
                : "Request body is not valid JSON";
        return build(HttpStatus.BAD_REQUEST, message, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String expected = ex.getRequiredType() != null ? describeType(ex.getRequiredType()) : "a different type";
        String problem = "Invalid value '" + ex.getValue() + "', expected " + expected;
        return build(HttpStatus.BAD_REQUEST, ex.getName() + ": " + problem, Map.of(ex.getName(), problem));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleMissingParam(MissingServletRequestParameterException ex) {
        String problem = "Required parameter is missing";
        return build(HttpStatus.BAD_REQUEST, ex.getParameterName() + ": " + problem,
                Map.of(ex.getParameterName(), problem));
    }

    @ExceptionHandler({BadRequestException.class, IllegalArgumentException.class})
    public ResponseEntity<ApiResponse<Object>> handleBadRequest(RuntimeException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Object>> handleUploadTooLarge(MaxUploadSizeExceededException ex) {
        return build(HttpStatus.CONTENT_TOO_LARGE, "Uploaded file is too large", null);
    }

    // ---- Lookups and conflicts ----

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleNotFound(ResourceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), null);
    }

    @ExceptionHandler(EntityExistsException.class)
    public ResponseEntity<ApiResponse<Object>> handleExists(EntityExistsException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), null);
    }

    /** The database refused the write: translate the constraint into something a person can act on. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleDataIntegrity(DataIntegrityViolationException ex) {
        String db = ex.getMostSpecificCause().getMessage();
        db = db == null ? "" : db;
        Matcher m;

        if ((m = NOT_NULL_COLUMN.matcher(db)).find()) {
            String field = toCamelCase(m.group(1));
            return build(HttpStatus.BAD_REQUEST, field + " is required", Map.of(field, "is required"));
        }
        if ((m = UNIQUE_KEY.matcher(db)).find()) {
            String field = toCamelCase(m.group(1));
            String problem = "'" + m.group(2) + "' is already in use";
            return build(HttpStatus.CONFLICT, field + ": " + problem, Map.of(field, problem));
        }
        if ((m = REFERENCED_BY.matcher(db)).find()) {
            return build(HttpStatus.CONFLICT,
                    "This record is still linked to " + describeTable(m.group(1))
                            + " and cannot be deleted. Remove or reassign those first.", null);
        }
        if ((m = MISSING_REFERENCE.matcher(db)).find()) {
            String field = toCamelCase(m.group(1));
            String problem = "No record exists with id '" + m.group(2) + "'";
            return build(HttpStatus.BAD_REQUEST, field + ": " + problem, Map.of(field, problem));
        }

        log.warn("Unmapped data integrity violation: {}", db);
        return build(HttpStatus.CONFLICT, "The request conflicts with existing data", null);
    }

    // ---- Auth ----

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Object>> handleAuthentication(AuthenticationException ex) {
        return build(HttpStatus.UNAUTHORIZED, ex.getMessage(), null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Object>> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "You do not have permission to perform this action", null);
    }

    // ---- Routing ----

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleNoRoute(NoResourceFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "Endpoint not found: /" + ex.getResourcePath(), null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethod(HttpRequestMethodNotSupportedException ex) {
        return build(HttpStatus.METHOD_NOT_ALLOWED,
                ex.getMethod() + " is not supported here. Use: " + ex.getSupportedHttpMethods(), null);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Content-Type " + ex.getContentType() + " is not supported. Use: " + ex.getSupportedMediaTypes(), null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Object>> handleResponseStatus(ResponseStatusException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        String message = ex.getReason() != null ? ex.getReason()
                : status != null ? status.getReasonPhrase() : "Request failed";
        return build(status != null ? status : HttpStatus.BAD_REQUEST, message, null);
    }

    // ---- Everything else ----

    /**
     * Services throw plain RuntimeException with messages written for users
     * ("A Staff member with this email already exists", "No staff found"); pass those through.
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse<Object>> handleRuntime(RuntimeException ex) {
        if (ex.getClass() != RuntimeException.class || ex.getMessage() == null || ex.getCause() != null) {
            return handleUnexpected(ex);
        }
        String message = ex.getMessage();
        String lower = message.toLowerCase(Locale.ROOT);
        HttpStatus status = lower.contains("already") ? HttpStatus.CONFLICT
                : (lower.startsWith("no ") || lower.contains("not found")) ? HttpStatus.NOT_FOUND
                : HttpStatus.BAD_REQUEST;
        return build(status, message, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleUnexpected(Exception ex) {
        log.error("Unhandled error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "Something went wrong on the server. Please try again or contact support.", null);
    }

    // ---- helpers ----

    private static <T extends Throwable> T findCause(Throwable ex, Class<T> type) {
        for (Throwable t = ex; t != null && t.getCause() != t; t = t.getCause()) {
            if (type.isInstance(t)) return type.cast(t);
        }
        return null;
    }

    private static <T> ResponseEntity<ApiResponse<T>> build(HttpStatus status, String message, T data) {
        return ResponseEntity.status(status).body(ApiResponse.error(message, data));
    }

    private static String fieldPath(DatabindException ex) {
        String path = ex.getPath().stream()
                .map(ref -> ref.getPropertyName() != null ? ref.getPropertyName() : "[" + ref.getIndex() + "]")
                .collect(Collectors.joining(".")).replace(".[", "[");
        return path.isEmpty() ? "body" : path;
    }

    private static String describeType(Class<?> type) {
        if (type.isEnum()) return "one of " + Arrays.toString(type.getEnumConstants());
        return switch (type.getSimpleName()) {
            case "UUID" -> "a UUID (e.g. 3fa85f64-5717-4562-b3fc-2c963f66afa6)";
            case "LocalDate" -> "a date in the format yyyy-MM-dd";
            case "LocalDateTime" -> "a date-time in the format yyyy-MM-ddTHH:mm:ss";
            case "Integer", "int", "Long", "long" -> "a whole number";
            case "BigDecimal", "Double", "double", "Float", "float" -> "a number";
            case "Boolean", "boolean" -> "true or false";
            default -> type.getSimpleName();
        };
    }

    private static String toCamelCase(String column) {
        String[] parts = column.split("_");
        StringBuilder sb = new StringBuilder(parts[0]);
        for (int i = 1; i < parts.length; i++) {
            if (!parts[i].isEmpty()) sb.append(Character.toUpperCase(parts[i].charAt(0))).append(parts[i].substring(1));
        }
        return sb.toString();
    }

    /** bloom_school_user -> "a user account", bloom_staff_subjects -> "staff subjects". */
    private static String describeTable(String table) {
        if (table.equals("bloom_school_user")) return "a user account";
        String name = table.replaceFirst("^bloom_(school_|sch_)?", "").replace('_', ' ');
        return name.isBlank() ? "other records" : "other records (" + name + ")";
    }
}
