package com.chocolatada.webmmorpg.playerclass.api;

import com.chocolatada.webmmorpg.shared.api.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = PlayerClassController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ClassExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ClassExceptionHandler.class);

    @ExceptionHandler(ClassApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleClass(ClassApiException exception) {
        return ResponseEntity.status(exception.getStatus()).body(ApiResponse.error(exception.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception) {
        log.error("Unexpected Class module request failure", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("Error interno del servidor"));
    }
}
