package com.foundhive.exception;

/**
 * Throw this when the thing someone asked for does not exist (or they are not allowed to know it exists).
 * {@link ApiErrorHandler} turns it into a 404 Not Found answer.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
