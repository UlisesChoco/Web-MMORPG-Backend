package com.chocolatada.webmmorpg;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class WebMmorpgApplication {
    public static void main(String[] args) {
        SpringApplication.run(WebMmorpgApplication.class, args);
    }
}
