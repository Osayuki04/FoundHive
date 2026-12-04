package com.foundhive.exception;

/**
 * Throw this when a request is fine on its own but clashes with what is already saved,
 * for example claiming an item that was already claimed.
 * {@link ApiErrorHandler} turns it into a 409 Conflict answer.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
