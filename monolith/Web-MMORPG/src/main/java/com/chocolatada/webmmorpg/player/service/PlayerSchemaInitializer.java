package com.chocolatada.webmmorpg.player.service;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class PlayerSchemaInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(PlayerSchemaInitializer.class);
    private static final String INDEX_NAME = "uq_player_class_name_ci";
    private static final String ALIVE_LOCK_INDEX_NAME = "idx_player_class_user_alive";
    private final JdbcTemplate jdbc;

    public PlayerSchemaInitializer(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void run(ApplicationArguments args) {
        abortOnDuplicateNames();
        abortOnMultipleAlivePlayers();
        ensureCaseInsensitiveNameIndex();
        ensureAliveLookupIndex();
    }

    private void abortOnDuplicateNames() {
        List<Map<String, Object>> duplicates = jdbc.queryForList(
                "SELECT LOWER(name) AS normalized_name, GROUP_CONCAT(id ORDER BY id) AS player_ids "
                        + "FROM player.player_class GROUP BY LOWER(name) HAVING COUNT(*) > 1");
        if (!duplicates.isEmpty()) {
            throw new IllegalStateException("Player startup aborted: case-insensitive duplicate names exist: "
                    + duplicates + ". Resolve them manually; no player rows were changed.");
        }
    }

    private void abortOnMultipleAlivePlayers() {
        List<Map<String, Object>> duplicates = jdbc.queryForList(
                "SELECT user_id, GROUP_CONCAT(id ORDER BY id) AS player_ids "
                        + "FROM player.player_class WHERE alive = TRUE GROUP BY user_id HAVING COUNT(*) > 1");
        if (!duplicates.isEmpty()) {
            throw new IllegalStateException("Player startup aborted: users with multiple alive characters exist: "
                    + duplicates + ". Resolve them manually; no player rows were changed.");
        }
    }

    private void ensureCaseInsensitiveNameIndex() {
        Integer existing = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.statistics "
                        + "WHERE table_schema = 'player' AND table_name = 'player_class' AND index_name = ?",
                Integer.class, INDEX_NAME);
        if (existing != null && existing > 0) return;

        jdbc.execute("ALTER TABLE player.player_class ADD UNIQUE INDEX " + INDEX_NAME + " ((LOWER(name)))");
        log.info("Added case-insensitive Player name index {} after a clean preflight", INDEX_NAME);
    }

    private void ensureAliveLookupIndex() {
        Integer existing = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.statistics "
                        + "WHERE table_schema = 'player' AND table_name = 'player_class' "
                        + "AND index_name = ? AND non_unique = 1",
                Integer.class, ALIVE_LOCK_INDEX_NAME);
        if (existing != null && existing > 0) return;

        jdbc.execute("ALTER TABLE player.player_class ADD INDEX " + ALIVE_LOCK_INDEX_NAME + " (user_id, alive)");
        log.info("Added Player user/alive lookup index {} after a clean preflight", ALIVE_LOCK_INDEX_NAME);
    }
}
