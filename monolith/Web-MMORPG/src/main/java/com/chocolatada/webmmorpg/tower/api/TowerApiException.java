package com.chocolatada.webmmorpg.tower.api;

import org.springframework.http.HttpStatus;

public class TowerApiException extends RuntimeException {
    private final HttpStatus status;
    public TowerApiException(HttpStatus status, String message) { super(message); this.status = status; }
    public HttpStatus getStatus() { return status; }
}
