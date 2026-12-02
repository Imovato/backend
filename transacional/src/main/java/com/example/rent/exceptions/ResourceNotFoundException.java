package com.example.rent.exceptions;

public class ResourceNotFoundException extends RuntimeException {

    private static final long serialVersionUID = -5528826721501929445L;

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
