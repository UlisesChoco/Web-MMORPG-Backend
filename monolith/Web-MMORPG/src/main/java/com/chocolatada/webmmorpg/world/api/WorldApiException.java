package com.chocolatada.webmmorpg.world.api;
import org.springframework.http.HttpStatus;
public class WorldApiException extends RuntimeException {
 private final HttpStatus status;
 public WorldApiException(HttpStatus status,String message){super(message);this.status=status;}
 public HttpStatus getStatus(){return status;}
}
