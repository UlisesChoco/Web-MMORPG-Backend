CREATE DATABASE IF NOT EXISTS `loot`;
USE `loot`;

CREATE TABLE IF NOT EXISTS `enemy_item_drop` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    enemy_id BIGINT NOT NULL,
    item_id BIGINT NULL,
    probability FLOAT NOT NULL
);
