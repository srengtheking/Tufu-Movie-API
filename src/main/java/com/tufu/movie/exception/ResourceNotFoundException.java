package com.tufu.movie.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class ResourceNotFoundException extends ResponseStatusException {

    public ResourceNotFoundException(String what) {
        super(HttpStatus.NOT_FOUND, what + " not found");
    }
}
