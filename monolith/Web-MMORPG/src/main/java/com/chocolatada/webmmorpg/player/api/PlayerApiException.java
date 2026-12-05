package com.chocolatada.webmmorpg.player.api;

import org.springframework.http.HttpStatus;

public class PlayerApiException extends RuntimeException {
    private final HttpStatus status;
    public PlayerApiException(HttpStatus status, String message) { super(message); this.status = status; }
    public HttpStatus getStatus() { return status; }
}
