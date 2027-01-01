package com.codingonapotato.illuminactivity.rest.exception;

/**
 * Thrown when the resource identified by the request URL does not exist. The message is returned to the client
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String resourceName) {
        super(String.format("%s does not exist", resourceName));
    }
}
