package com.chocolatada.webmmorpg.loot.api;

import org.springframework.http.HttpStatus;

public class LootApiException extends RuntimeException {
    private final HttpStatus status;

    public LootApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
