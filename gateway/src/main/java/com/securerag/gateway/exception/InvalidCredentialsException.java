package com.securerag.gateway.exception;

/**
 * Thrown when login fails (wrong username, wrong password, or disabled account).
 * Uses a single generic message so callers cannot tell which accounts exist.
 *
 * Mapped to HTTP 401 in {@code GlobalExceptionHandler} so this exception stays free of HTTP concerns.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid username or password");
    }
}
