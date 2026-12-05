package com.sudokode.shared.error;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        ErrorCode errorCode,
        String message,
        String path,
        String requestId,
        Map<String, String> fieldErrors) {}
