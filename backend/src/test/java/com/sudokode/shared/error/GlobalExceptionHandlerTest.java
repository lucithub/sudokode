package com.sudokode.shared.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sudokode.shared.web.RequestIdFilter;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

class GlobalExceptionHandlerTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC);

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler(FIXED_CLOCK);
        request = new MockHttpServletRequest("POST", "/api/v1/test");
        MDC.put(RequestIdFilter.MDC_KEY, "req-unit-123");
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void handlesDomainExceptionAcrossAllErrorCodes() {
        assertDomain(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST);
        assertDomain(ErrorCode.INVALID_REQUEST_BODY, HttpStatus.BAD_REQUEST);
        assertDomain(ErrorCode.INVALID_BOARD_SOLUTION, HttpStatus.BAD_REQUEST);
        assertDomain(ErrorCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        assertDomain(ErrorCode.FORBIDDEN, HttpStatus.FORBIDDEN);
        assertDomain(ErrorCode.INVALID_REFRESH_TOKEN, HttpStatus.UNAUTHORIZED);
        assertDomain(ErrorCode.METHOD_NOT_ALLOWED, HttpStatus.METHOD_NOT_ALLOWED);
        assertDomain(ErrorCode.UNSUPPORTED_MEDIA_TYPE, HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        assertDomain(ErrorCode.RESOURCE_NOT_FOUND, HttpStatus.NOT_FOUND);
        assertDomain(ErrorCode.CONFLICT, HttpStatus.CONFLICT);
        assertDomain(ErrorCode.GAME_VERSION_CONFLICT, HttpStatus.CONFLICT);
        assertDomain(ErrorCode.DAILY_ATTEMPT_ALREADY_USED, HttpStatus.CONFLICT);
        assertDomain(ErrorCode.USERNAME_TAKEN, HttpStatus.CONFLICT);
        assertDomain(ErrorCode.RATE_LIMIT_EXCEEDED, HttpStatus.TOO_MANY_REQUESTS);
        assertDomain(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void handlesValidationWithFieldAndGlobalErrors() {
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "payload");
        binding.addError(new FieldError("payload", "board", "must be 81 chars"));
        binding.addError(new ObjectError("payload", "invalid state"));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(mock(MethodParameter.class), binding);
        ResponseEntity<ApiErrorResponse> res = handler.handleValidation(ex, request);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().errorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR);
        assertThat(res.getBody().fieldErrors())
                .containsEntry("board", "must be 81 chars")
                .containsEntry("payload", "invalid state");
        assertThat(res.getBody().requestId()).isEqualTo("req-unit-123");
    }

    @Test
    void handlesUnreadableBodyTypeMismatchAndMissingParam() {
        HttpMessageNotReadableException unreadable =
                new HttpMessageNotReadableException("bad json", mock(HttpInputMessage.class));
        assertThat(handler.handleUnreadableBody(unreadable, request).getBody().errorCode())
                .isEqualTo(ErrorCode.INVALID_REQUEST_BODY);

        MethodArgumentTypeMismatchException mismatch = mock(MethodArgumentTypeMismatchException.class);
        when(mismatch.getName()).thenReturn("id");
        ResponseEntity<ApiErrorResponse> mismatchRes = handler.handleTypeMismatch(mismatch, request);
        assertThat(mismatchRes.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(mismatchRes.getBody().fieldErrors()).containsEntry("id", "Invalid value");

        MissingServletRequestParameterException missing =
                new MissingServletRequestParameterException("difficulty", "String");
        ResponseEntity<ApiErrorResponse> missingRes = handler.handleMissingParam(missing, request);
        assertThat(missingRes.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(missingRes.getBody().fieldErrors()).containsEntry("difficulty", "Required parameter is missing");
    }

    @Test
    void handlesMethodNotSupportedMediaTypeOptimisticLockAndUnexpected() {
        HttpRequestMethodNotSupportedException methodEx =
                new HttpRequestMethodNotSupportedException("DELETE", List.of("GET"));
        ResponseEntity<ApiErrorResponse> methodRes = handler.handleMethodNotSupported(methodEx, request);
        assertThat(methodRes.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(methodRes.getHeaders().getAllow()).containsExactly(org.springframework.http.HttpMethod.GET);

        HttpMediaTypeNotSupportedException mediaEx = new HttpMediaTypeNotSupportedException("text/plain");
        assertThat(handler.handleMediaTypeNotSupported(mediaEx, request).getStatusCode())
                .isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE);

        ObjectOptimisticLockingFailureException lockEx =
                new ObjectOptimisticLockingFailureException("GameSession", "1");
        ResponseEntity<ApiErrorResponse> lockRes = handler.handleOptimisticLock(lockEx, request);
        assertThat(lockRes.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(lockRes.getBody().errorCode()).isEqualTo(ErrorCode.GAME_VERSION_CONFLICT);

        ResponseEntity<ApiErrorResponse> unexpectedRes =
                handler.handleUnexpected(new RuntimeException("boom"), request);
        assertThat(unexpectedRes.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(unexpectedRes.getBody().errorCode()).isEqualTo(ErrorCode.INTERNAL_ERROR);
    }

    @Test
    void handlesDataIntegrityViolationForUsernameIndexAndGenericConflict() {
        DataIntegrityViolationException usernameEx = new DataIntegrityViolationException(
                "could not execute statement",
                new RuntimeException(
                        "ERROR: duplicate key value violates unique constraint \"users_username_lower_idx\""));
        ResponseEntity<ApiErrorResponse> usernameRes = handler.handleDataIntegrityViolation(usernameEx, request);
        assertThat(usernameRes.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(usernameRes.getBody()).isNotNull();
        assertThat(usernameRes.getBody().errorCode()).isEqualTo(ErrorCode.USERNAME_TAKEN);

        DataIntegrityViolationException otherEx =
                new DataIntegrityViolationException("duplicate key violates oauth_accounts_provider_key");
        ResponseEntity<ApiErrorResponse> otherRes = handler.handleDataIntegrityViolation(otherEx, request);
        assertThat(otherRes.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(otherRes.getBody()).isNotNull();
        assertThat(otherRes.getBody().errorCode()).isEqualTo(ErrorCode.CONFLICT);
    }

    private void assertDomain(ErrorCode code, HttpStatus expectedStatus) {
        DomainException ex = new DomainException(code, "msg-" + code.name());
        ResponseEntity<ApiErrorResponse> res = handler.handleDomain(ex, request);
        assertThat(res.getStatusCode()).isEqualTo(expectedStatus);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().errorCode()).isEqualTo(code);
        assertThat(res.getBody().message()).isEqualTo("msg-" + code.name());
    }
}
