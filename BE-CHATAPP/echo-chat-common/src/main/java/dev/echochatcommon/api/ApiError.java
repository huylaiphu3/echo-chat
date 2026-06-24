package dev.echochatcommon.api;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        String code,
        String message,
        List<ApiViolation> details,
        String traceId,
        String requestId,
        Instant timestamp
) {
}
