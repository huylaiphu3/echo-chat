package dev.echochatcommon.error;

import dev.echochatcommon.api.ApiViolation;

import java.util.List;

public class BaseException extends RuntimeException{
    private final ErrorCode errorCode;
    private final List<ApiViolation> details;
    public BaseException(ErrorCode errorCode) {
        this(errorCode, errorCode.defaultMessage());
    }

    public BaseException(ErrorCode errorCode, String message) {
        this(errorCode, message, List.of());
    }

    public BaseException(ErrorCode errorCode, String message, List<ApiViolation> details) {
        super(message);
        this.errorCode = errorCode;
        this.details = List.copyOf(details);
    }
    public ErrorCode getErrorCode() {
        return errorCode;
    }
    public List<ApiViolation> getDetails() {
        return details;
    }

}
