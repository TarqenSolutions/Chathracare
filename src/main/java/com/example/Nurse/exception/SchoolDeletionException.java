package com.example.Nurse.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
public class SchoolDeletionException extends RuntimeException {
    public SchoolDeletionException(String message) {
        super(message);
    }
}