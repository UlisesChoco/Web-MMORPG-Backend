package com.chocolatada.webmmorpg.playerclass.api;

import org.springframework.http.HttpStatus;

public class ClassApiException extends RuntimeException {
    private final HttpStatus status;

    public ClassApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
