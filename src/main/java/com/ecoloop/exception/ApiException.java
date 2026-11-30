package com.ecoloop.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Base class for all application exceptions — carries an HTTP status. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
