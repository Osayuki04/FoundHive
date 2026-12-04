package com.foundhive.exception;

/**
 * Throw this when the request itself is wrong in a way the annotations on the request record
 * cannot check, for example "keys must say how many keys there are".
 * {@link ApiErrorHandler} turns it into a 400 Bad Request answer.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
