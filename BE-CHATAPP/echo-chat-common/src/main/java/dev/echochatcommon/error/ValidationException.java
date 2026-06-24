package dev.echochatcommon.error;

import dev.echochatcommon.api.ApiViolation;

import java.util.List;

public class ValidationException extends BaseException {
    public ValidationException(String message, List<ApiViolation> details) {
        super(ErrorCode.VALIDATION_ERROR,message,details);
    }
}
