package com.securerag.gateway.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when login fails (wrong username, wrong password, or disabled account).
 * Uses a single generic message so callers cannot tell which accounts exist.
 *
 * Temporary @ResponseStatus keeps Step 1 green before GlobalExceptionHandler is added;
 * removed in the next commit so HTTP mapping lives in one place.
 */
@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid username or password");
    }
}
