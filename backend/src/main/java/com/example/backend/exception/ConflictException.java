package com.example.backend.exception;
import org.springframework.http.HttpStatus;

public class ConflictException extends ApiException {        // 409
    public ConflictException(String message) { super(HttpStatus.CONFLICT, message); }
}
