package com.ems.backend.common.response;

import java.time.Instant;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data,
        Instant timestamp,
        String path,
        @JsonInclude(JsonInclude.Include.NON_NULL) Map<String, String> errors) {

    public static <T> ApiResponse<T> success(String message, T data, String path) {
        return new ApiResponse<>(true, message, data, Instant.now(), path, null);
    }

    public static ApiResponse<Void> failure(String message, String path) {
        return new ApiResponse<>(false, message, null, Instant.now(), path, null);
    }

    public static ApiResponse<Map<String, String>> validationFailure(
            String message,
            Map<String, String> errors,
            String path) {
        return new ApiResponse<>(false, message, errors, Instant.now(), path, errors);
    }
}
