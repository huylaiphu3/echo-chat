package dev.echochatcommon.error;

import dev.echochatcommon.api.ApiError;
import dev.echochatcommon.api.ApiResponse;
import dev.echochatcommon.api.ApiViolation;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    @ExceptionHandler(BaseException.class)
    public ResponseEntity<ApiResponse<Void>> handleBaseException(BaseException ex, HttpServletRequest request) {
        return ResponseEntity.status(ex.getErrorCode().httpStatus())
                .body(ApiResponse.failure(toApiError(
                        ex.getErrorCode(),
                        ex.getMessage(),
                        ex.getDetails(),
                        request
                )));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        List<ApiViolation> details = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::toViolation)
                .toList();

        return ResponseEntity.badRequest()
                .body(ApiResponse.failure(toApiError(
                        ErrorCode.VALIDATION_ERROR,
                        ErrorCode.VALIDATION_ERROR.defaultMessage(),
                        details,
                        request
                )));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingRequestHeader(
            MissingRequestHeaderException ex,
            HttpServletRequest request
    ) {
        List<ApiViolation> details = List.of(
                new ApiViolation(ex.getHeaderName(), "Required header is missing", null)
        );

        return ResponseEntity.badRequest()
                .body(ApiResponse.failure(toApiError(
                        ErrorCode.VALIDATION_ERROR,
                        ErrorCode.VALIDATION_ERROR.defaultMessage(),
                        details,
                        request
                )));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.failure(toApiError(
                        ErrorCode.INTERNAL_ERROR,
                        ErrorCode.INTERNAL_ERROR.defaultMessage(),
                        List.of(),
                        request
                )));
    }

    private ApiViolation toViolation(FieldError fieldError) {
        return new ApiViolation(
                fieldError.getField(),
                fieldError.getDefaultMessage(),
                fieldError.getRejectedValue()
        );
    }

    private ApiError toApiError(
            ErrorCode errorCode,
            String message,
            List<ApiViolation> details,
            HttpServletRequest request
    ) {
        return new ApiError(
                errorCode.code(),
                message,
                details,
                null,
                request.getHeader("X-Request-Id"),
                Instant.now()
        );
    }
}
