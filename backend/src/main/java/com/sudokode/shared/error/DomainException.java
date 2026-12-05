package com.sudokode.shared.error;

public class DomainException extends RuntimeException {

    private final ErrorCode errorCode;
    private final int httpStatus;

    public DomainException(ErrorCode errorCode, int httpStatus, String message) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }

    public int httpStatus() {
        return httpStatus;
    }
}
