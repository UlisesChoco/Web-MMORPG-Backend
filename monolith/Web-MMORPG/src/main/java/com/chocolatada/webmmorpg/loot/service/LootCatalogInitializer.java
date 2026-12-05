package com.chocolatada.webmmorpg.loot.service;

import com.chocolatada.webmmorpg.inventory.service.InventoryOperations;
import com.chocolatada.webmmorpg.loot.config.LootCatalogProperties;
import com.chocolatada.webmmorpg.loot.config.LootCatalogProperties.DropDefinition;
import com.chocolatada.webmmorpg.world.api.WorldApiException;
import com.chocolatada.webmmorpg.world.service.WorldOperations;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(50)
public class LootCatalogInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(LootCatalogInitializer.class);

    private final JdbcTemplate jdbc;
    private final LootCatalogProperties catalog;
    private final WorldOperations world;
    private final InventoryOperations inventory;

    public LootCatalogInitializer(JdbcTemplate jdbc, LootCatalogProperties catalog,
                                  WorldOperations world, InventoryOperations inventory) {
        this.jdbc = jdbc;
        this.catalog = catalog;
        this.world = world;
        this.inventory = inventory;
    }

    @Override
    public void run(ApplicationArguments args) {
        validateCatalog();
        ensureItemIdNullable();
        insertMissingDrops();
    }

    private void validateCatalog() {
        if (catalog.getDrops() == null) throw invalid("Loot YAML drops must be a list");
        Set<Long> ids = new HashSet<>();
        Map<Long, List<DropDefinition>> byEnemy = new HashMap<>();
        for (DropDefinition drop : catalog.getDrops()) {
            if (drop.getId() == null || drop.getId() <= 0 || !ids.add(drop.getId())) {
                throw invalid("Loot drop IDs must be unique positive integers");
            }
            if (drop.getEnemyId() == null || drop.getEnemyId() <= 0) {
                throw invalid("Loot enemyId must be a positive integer");
            }
            if (drop.getItemId() != null && drop.getItemId() <= 0) {
                throw invalid("Loot itemId must be positive or null for no-drop");
            }
            Float probability = drop.getProbability();
            if (probability == null || !Float.isFinite(probability) || probability < 0 || probability > 1) {
                throw invalid("Loot probability must be finite and within [0, 1]");
            }
            byEnemy.computeIfAbsent(drop.getEnemyId(), ignored -> new ArrayList<>()).add(drop);
        }

        for (Map.Entry<Long, List<DropDefinition>> entry : byEnemy.entrySet()) {
            long enemyId = entry.getKey();
            validateReferences(enemyId, entry.getValue());
            validateEnemyTable(enemyId, entry.getValue());
        }
    }

    private void validateReferences(long enemyId, List<DropDefinition> drops) {
        try {
            world.getEnemyForModule(enemyId);
        } catch (WorldApiException exception) {
            if (exception.getStatus() == HttpStatus.NOT_FOUND) {
                throw invalid("Loot catalog references missing World enemy id=" + enemyId);
            }
            throw exception;
        }
        for (DropDefinition drop : drops) {
            if (drop.getItemId() != null && !inventory.itemExists(drop.getItemId())) {
                throw invalid("Loot catalog references missing Inventory item id=" + drop.getItemId());
            }
        }
    }

    private void validateEnemyTable(long enemyId, List<DropDefinition> drops) {
        BigDecimal itemSum = BigDecimal.ZERO;
        int noDropRows = 0;
        DropDefinition noDrop = null;
        for (DropDefinition drop : drops) {
            if (drop.getItemId() == null) {
                noDropRows++;
                noDrop = drop;
            } else {
                itemSum = itemSum.add(new BigDecimal(Float.toString(drop.getProbability())));
            }
        }
        if (itemSum.compareTo(BigDecimal.ONE) > 0) {
            throw invalid("Loot probabilities exceed 1 for enemy id=" + enemyId);
        }
        if (noDropRows != 1) {
            throw invalid("Loot catalog must contain exactly one no-drop row for enemy id=" + enemyId);
        }
        BigDecimal residual = BigDecimal.ONE.subtract(itemSum);
        BigDecimal noDropProbability = new BigDecimal(Float.toString(noDrop.getProbability()));
        if (noDropProbability.compareTo(residual) != 0) {
            throw invalid("Loot no-drop probability must equal the residual for enemy id=" + enemyId);
        }
    }

    private void ensureItemIdNullable() {
        List<Map<String, Object>> columns = jdbc.queryForList(
                "SELECT is_nullable FROM information_schema.columns "
                        + "WHERE table_schema = 'loot' AND table_name = 'enemy_item_drop' AND column_name = 'item_id'");
        if (columns.isEmpty()) throw invalid("loot.enemy_item_drop.item_id column was not found");
        Object nullable = columns.get(0).get("is_nullable");
        if ("NO".equalsIgnoreCase(String.valueOf(nullable))) {
            jdbc.execute("ALTER TABLE loot.enemy_item_drop MODIFY COLUMN item_id BIGINT NULL");
            log.info("Changed loot.enemy_item_drop.item_id to nullable for explicit no-drop rows");
        } else if (!"YES".equalsIgnoreCase(String.valueOf(nullable))) {
            throw invalid("Could not verify nullability of loot.enemy_item_drop.item_id");
        }
    }

    private void insertMissingDrops() {
        for (DropDefinition drop : catalog.getDrops()) {
            Integer exists = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM loot.enemy_item_drop WHERE id = ?", Integer.class, drop.getId());
            if (exists != null && exists > 0) continue;
            jdbc.update("INSERT INTO loot.enemy_item_drop (id, enemy_id, item_id, probability) VALUES (?, ?, ?, ?)",
                    drop.getId(), drop.getEnemyId(), drop.getItemId(), drop.getProbability());
        }
    }

    private static IllegalStateException invalid(String message) {
        return new IllegalStateException("Invalid Loot catalog: " + message);
    }
}
