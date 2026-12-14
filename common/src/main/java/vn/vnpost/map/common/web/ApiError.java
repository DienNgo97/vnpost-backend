package vn.vnpost.map.common.web;

import java.time.Instant;
import java.util.Map;

/** Error body returned by every service. */
public record ApiError(String code, String message, Map<String, String> fields, Instant timestamp) {

    public static ApiError of(String code, String message) {
        return new ApiError(code, message, Map.of(), Instant.now());
    }
}
