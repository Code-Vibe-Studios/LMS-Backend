package com.example.lms.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiErrorResponse(
        boolean success,
        String message,
        Map<String, String> errors,
        Instant timestamp
) {

    public static ApiErrorResponse of(String message) {
        return new ApiErrorResponse(false, message, Collections.emptyMap(), Instant.now());
    }

    public static ApiErrorResponse of(String message, Map<String, String> errors) {
        return new ApiErrorResponse(false, message, errors == null ? Collections.emptyMap() : errors, Instant.now());
    }
}

