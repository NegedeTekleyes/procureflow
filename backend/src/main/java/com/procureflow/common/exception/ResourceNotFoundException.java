package com.procureflow.common.exception;

public class ResourceNotFoundException extends ApiException {
    public ResourceNotFoundException(String message)
    // passes that message to ApiException.
    {
        super(message);
    }
}
