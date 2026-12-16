package com.procureflow.common.exception;

public class ApiException extends RuntimeException{

    // this constructor accepts error message
    public ApiException(String message){
        // send the error message to the JAVA EXCEPTIONS
        super(message);
    }
}
