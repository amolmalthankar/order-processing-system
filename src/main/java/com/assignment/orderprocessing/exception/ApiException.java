package com.assignment.orderprocessing.exception;

public class ApiException extends RuntimeException {
    private final String code;
    private final int httpStatus;

    public ApiException(String message, String code, int httpStatus) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
