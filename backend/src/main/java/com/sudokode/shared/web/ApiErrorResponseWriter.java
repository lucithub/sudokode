package com.sudokode.shared.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sudokode.shared.error.ApiErrorResponse;
import com.sudokode.shared.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.http.MediaType;

final class ApiErrorResponseWriter {

    private ApiErrorResponseWriter() {}

    static void write(
            ObjectMapper objectMapper,
            Clock clock,
            HttpServletRequest request,
            HttpServletResponse response,
            int status,
            ErrorCode errorCode,
            String message)
            throws IOException {
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(clock),
                status,
                errorCode,
                message,
                request.getRequestURI(),
                MDC.get(RequestIdFilter.MDC_KEY),
                Map.of());
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
