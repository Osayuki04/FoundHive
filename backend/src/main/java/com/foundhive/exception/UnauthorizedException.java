package com.foundhive.exception;

/**
 * "We don't know who you are": a wrong password, or a missing or expired token. Becomes 401.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
