package com.chocolatada.webmmorpg.tower.service;

import com.chocolatada.webmmorpg.tower.config.TowerCatalogProperties;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(40)
public class TowerCatalogInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(TowerCatalogInitializer.class);
    private static final String FLOOR_INDEX = "uq_tower_floor";
    private static final String PLAYER_INDEX = "uq_tower_progress_player";

    private final JdbcTemplate jdbc;
    private final TowerCatalogProperties catalog;

    public TowerCatalogInitializer(JdbcTemplate jdbc, TowerCatalogProperties catalog) {
        this.jdbc = jdbc;
        this.catalog = catalog;
    }

    @Override
    public void run(ApplicationArguments args) {
        abortOnDuplicateFloors();
        abortOnDuplicateProgress();
        ensureUniqueIndex("tower", "floor", FLOOR_INDEX);
        ensureUniqueIndex("tower_player_progress", "player_id", PLAYER_INDEX);
        insertMissingFloors();
        insertMissingEnemyLinks();
    }

    private void abortOnDuplicateFloors() {
        List<Map<String, Object>> duplicates = jdbc.queryForList(
                "SELECT floor, GROUP_CONCAT(id ORDER BY id) AS tower_ids FROM tower.tower "
                        + "GROUP BY floor HAVING COUNT(*) > 1");
        if (!duplicates.isEmpty()) {
            throw new IllegalStateException("Tower startup aborted: duplicate floor values exist: " + duplicates
                    + ". Resolve them manually; no Tower rows were changed.");
        }
    }

    private void abortOnDuplicateProgress() {
        List<Map<String, Object>> duplicates = jdbc.queryForList(
                "SELECT player_id, GROUP_CONCAT(id ORDER BY id) AS progress_ids "
                        + "FROM tower.tower_player_progress GROUP BY player_id HAVING COUNT(*) > 1");
        if (!duplicates.isEmpty()) {
            throw new IllegalStateException("Tower startup aborted: players with duplicate progress rows exist: "
                    + duplicates + ". Resolve them manually; no Tower rows were changed.");
        }
    }

    private void ensureUniqueIndex(String table, String column, String indexName) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT non_unique, GROUP_CONCAT(column_name ORDER BY seq_in_index) AS indexed_columns "
                        + "FROM information_schema.statistics WHERE table_schema = 'tower' "
                        + "AND table_name = ? AND index_name = ? GROUP BY index_name, non_unique",
                table, indexName);
        if (!rows.isEmpty()) {
            Map<String, Object> index = rows.get(0);
            Object nonUnique = index.get("non_unique");
            Object indexedColumns = index.get("indexed_columns");
            if (nonUnique != null && ((Number) nonUnique).intValue() == 0 && column.equals(indexedColumns)) return;
            throw new IllegalStateException("Tower startup aborted: index " + indexName
                    + " already exists with an unexpected definition. Resolve it manually.");
        }
        jdbc.execute("ALTER TABLE tower." + table + " ADD UNIQUE INDEX " + indexName + " (" + column + ")");
        log.info("Added Tower unique index {} after a clean preflight", indexName);
    }

    private void insertMissingFloors() {
        for (Map<String, Object> floor : catalog.getFloors()) {
            long id = positiveLong(floor, "id");
            long floorNumber = positiveLong(floor, "floor");
            if (floorNumber > Integer.MAX_VALUE) throw invalid("floor exceeds integer range");
            String range = text(floor, "levelRange");
            List<Map<String, Object>> existingById = jdbc.queryForList(
                    "SELECT floor FROM tower.tower WHERE id = ?", id);
            if (!existingById.isEmpty()) {
                Object existingFloor = existingById.get(0).get("floor");
                if (existingFloor instanceof Number number && number.longValue() != floorNumber) {
                    throw invalid("floor id=" + id + " is already assigned to floor=" + number.longValue()
                            + "; refusing to overwrite existing Tower data");
                }
                continue;
            }
            Integer existingFloor = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM tower.tower WHERE floor = ?", Integer.class, floorNumber);
            if (existingFloor != null && existingFloor > 0) continue;
            jdbc.update("INSERT INTO tower.tower (id, floor, level_range) VALUES (?, ?, ?)", id, floorNumber, range);
        }
    }

    private void insertMissingEnemyLinks() {
        for (Map<String, Object> link : catalog.getEnemies()) {
            long towerId = positiveLong(link, "towerId");
            long enemyId = positiveLong(link, "enemyId");
            Integer towerExists = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM tower.tower WHERE id = ?", Integer.class, towerId);
            if (towerExists == null || towerExists == 0) {
                throw invalid("enemy association references missing tower id=" + towerId);
            }
            Integer enemyExists = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM world.enemy WHERE id = ?", Integer.class, enemyId);
            if (enemyExists == null || enemyExists == 0) {
                throw invalid("enemy association references missing World enemy id=" + enemyId);
            }
            Integer linkExists = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM tower.tower_enemy WHERE tower_id = ? AND enemy_id = ?",
                    Integer.class, towerId, enemyId);
            if (linkExists == null || linkExists == 0) {
                jdbc.update("INSERT INTO tower.tower_enemy (tower_id, enemy_id) VALUES (?, ?)", towerId, enemyId);
            }
        }
    }

    private static long positiveLong(Map<String, Object> values, String key) {
        Object value = values.get(key);
        if (!(value instanceof Number number) || number.longValue() <= 0) {
            throw invalid("invalid Tower catalog field " + key);
        }
        return number.longValue();
    }

    private static String text(Map<String, Object> values, String key) {
        Object value = values.get(key);
        if (!(value instanceof String text) || text.isBlank()) throw invalid("invalid Tower catalog field " + key);
        return text;
    }

    private static IllegalStateException invalid(String message) {
        return new IllegalStateException("Invalid Tower catalog: " + message);
    }
}
