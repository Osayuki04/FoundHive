package com.foundhive.exception;

/**
 * "We know who you are, but you can't do this." Becomes 403.
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
