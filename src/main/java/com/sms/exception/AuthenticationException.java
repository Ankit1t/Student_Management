package com.sms.exception;

/**
 * Thrown when authentication fails (bad credentials, locked or disabled account).
 * The message is safe to show to the user.
 */
public class AuthenticationException extends RuntimeException {

    public AuthenticationException(String message) {
        super(message);
    }
}
