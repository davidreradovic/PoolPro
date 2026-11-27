package com.example.backend.exception;
import org.springframework.http.HttpStatus;

public class ForbiddenException extends ApiException {       // 403
    public ForbiddenException(String message) { super(HttpStatus.FORBIDDEN, message); }
}
