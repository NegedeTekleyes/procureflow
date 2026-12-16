package com.procureflow.common.exception;

public class ServiceValidationException extends ApiException {

    private final String code;
    private final String field;

    public ServiceValidationException(String message, String code, String field) {
        super(message);
        this.code = code;
        this.field = field;
    }

    public String getCode() {
        return code;
    }

    public String getField() {
        return field;
    }
}