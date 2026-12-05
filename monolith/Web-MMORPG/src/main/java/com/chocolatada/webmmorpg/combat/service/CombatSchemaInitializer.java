package com.chocolatada.webmmorpg.combat.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(100)
public class CombatSchemaInitializer implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public CombatSchemaInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.execute("CREATE TABLE IF NOT EXISTS combat.combat_idempotency ("
                + "id BIGINT NOT NULL AUTO_INCREMENT, "
                + "user_id BIGINT NOT NULL, "
                + "idempotency_key CHAR(36) NOT NULL, "
                + "request_hash CHAR(64) NOT NULL, "
                + "status VARCHAR(16) NOT NULL, "
                + "response_json LONGTEXT NULL, "
                + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, "
                + "PRIMARY KEY (id), "
                + "UNIQUE KEY uq_combat_idempotency_user_key (user_id, idempotency_key)"
                + ") ENGINE=InnoDB");
    }
}
