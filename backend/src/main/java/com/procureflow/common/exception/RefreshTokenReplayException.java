
package com.procureflow.common.exception;

public class RefreshTokenReplayException extends RuntimeException {

    public RefreshTokenReplayException() {
        super("Refresh token reuse detected");
    }
}
