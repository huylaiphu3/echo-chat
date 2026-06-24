package dev.echochatcommon.error;


public enum ErrorCode {
    VALIDATION_ERROR("COMMON-400", 400, "Validation failed"),
    UNAUTHORIZED("COMMON-401", 401, "Authentication is required"),
    FORBIDDEN("COMMON-403", 403, "You are not allowed to perform this action"),
    NOT_FOUND("COMMON-404", 404, "Resource not found"),
    CONFLICT("COMMON-409", 409, "Resource conflict"),
    IDEMPOTENCY_KEY_REQUIRED("COMMON-428", 428, "Idempotency key is required"),
    UPSTREAM_TIMEOUT("COMMON-504", 504, "Upstream service timed out"),
    UPSTREAM_UNAVAILABLE("COMMON-503", 503, "Upstream service is unavailable"),
    UPSTREAM_BAD_RESPONSE("COMMON-502", 502, "Upstream service returned an invalid response"),
    THROTTLED("COMMON-429", 429, "Request has been throttled"),
    INTERNAL_ERROR("COMMON-500", 500, "Unexpected internal server error");

    private final String code;
    private final int httpStatus;
    private final String defaultMessage;

    ErrorCode(String code, int httpStatus, String defaultMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public String code() {
        return code;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
