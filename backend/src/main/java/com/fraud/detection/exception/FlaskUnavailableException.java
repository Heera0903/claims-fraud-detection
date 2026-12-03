package com.fraud.detection.exception;

import org.springframework.http.HttpStatus;

/**
 * Raised when the external Flask ML service is unreachable or returns
 * an invalid response. Mapped to a 502 with a meaningful message.
 */
public class FlaskUnavailableException extends ApiException {

    public FlaskUnavailableException(String message) {
        super(HttpStatus.BAD_GATEWAY, message);
    }

    public FlaskUnavailableException(String message, Throwable cause) {
        super(HttpStatus.BAD_GATEWAY, message);
        initCause(cause);
    }
}
