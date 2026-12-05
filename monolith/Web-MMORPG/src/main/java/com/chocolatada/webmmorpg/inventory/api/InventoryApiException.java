package com.chocolatada.webmmorpg.inventory.api;

import org.springframework.http.HttpStatus;

public class InventoryApiException extends RuntimeException {
    private final HttpStatus status;

    public InventoryApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}