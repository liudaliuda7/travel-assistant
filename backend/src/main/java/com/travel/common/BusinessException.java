package com.travel.common;

public class BusinessException extends RuntimeException {
    private final int code;
    private final String errorCode;

    public BusinessException(String message) {
        this(null, 400, message);
    }

    public BusinessException(int code, String message) {
        this(null, code, message);
    }

    public BusinessException(String errorCode, String message) {
        this(errorCode, 400, message);
    }

    public BusinessException(String errorCode, int code, String message) {
        super(message);
        this.errorCode = errorCode;
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
