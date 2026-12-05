CREATE DATABASE IF NOT EXISTS `combat`;
USE `combat`;

CREATE TABLE IF NOT EXISTS `combat_history` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    enemy_id BIGINT NOT NULL,
    total_turns INT NOT NULL,
    was_fatal BOOLEAN NOT NULL,
    date DATE DEFAULT (CURRENT_DATE)
);

CREATE TABLE IF NOT EXISTS `fatal_combat_replay` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    combat_history_id BIGINT NOT NULL,
    turn_log LONGTEXT NOT NULL,
    FOREIGN KEY (combat_history_id) REFERENCES combat_history(id)
);

CREATE TABLE IF NOT EXISTS `combat_idempotency` (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    idempotency_key CHAR(36) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    status VARCHAR(16) NOT NULL,
    response_json LONGTEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_combat_idempotency_user_key (user_id, idempotency_key)
) ENGINE=InnoDB;
