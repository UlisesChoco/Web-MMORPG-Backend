package com.chocolatada.webmmorpg.combat.api;

import org.springframework.http.HttpStatus;

public class CombatApiException extends RuntimeException {
    private final HttpStatus status;

    public CombatApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
