package com.chocolatada.webmmorpg.world.api;
import com.chocolatada.webmmorpg.shared.api.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
@RestControllerAdvice(assignableTypes=WorldController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WorldExceptionHandler {
 private static final Logger log=LoggerFactory.getLogger(WorldExceptionHandler.class);
 @ExceptionHandler(WorldApiException.class) public ResponseEntity<ApiResponse<Void>> handleWorld(WorldApiException e){return ResponseEntity.status(e.getStatus()).body(ApiResponse.error(e.getMessage()));}
 @ExceptionHandler(Exception.class) public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e){log.error("Unexpected World module request failure",e);return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.error("Error interno del servidor"));}
}
