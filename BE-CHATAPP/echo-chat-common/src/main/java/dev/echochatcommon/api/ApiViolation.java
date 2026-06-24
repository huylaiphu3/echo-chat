package dev.echochatcommon.api;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiViolation(
        String field,
        String reason,
        Object rejectedValue
) {
}
