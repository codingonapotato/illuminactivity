package com.codingonapotato.illuminactivity.rest.exception;

/**
 * Thrown when a request cannot be fulfilled because of its content. The message is returned to the client
 */
public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException(String message) {
        super(message);
    }
}
