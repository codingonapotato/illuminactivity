package com.codingonapotato.illuminactivity.application.exception;

public class DuplicateApplicationException extends RuntimeException {
    public DuplicateApplicationException(String path) {
        super(String.format("Application with path: '%s' already exists", path));
    }
}
