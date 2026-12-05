package com.chocolatada.webmmorpg.inventory.service;

import com.chocolatada.webmmorpg.inventory.config.InventoryCatalogProperties;
import com.chocolatada.webmmorpg.inventory.config.InventoryCatalogProperties.ItemDefinition;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(20)
public class InventoryCatalogInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(InventoryCatalogInitializer.class);
    private final JdbcTemplate jdbc;
    private final InventoryCatalogProperties catalog;

    public InventoryCatalogInitializer(JdbcTemplate jdbc, InventoryCatalogProperties catalog) {
        this.jdbc = jdbc;
        this.catalog = catalog;
    }

    @Override
    public void run(ApplicationArguments args) {
        validateCatalog();
        for (ItemDefinition item : catalog.getItems()) {
            Integer count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM inventory.item WHERE id = ?", Integer.class, item.getId());
            if (count != null && count > 0) continue;
            try {
                jdbc.update("INSERT INTO inventory.item "
                                + "(id, name, description, gold, required_level, type, slot, hp_bonus, atk_bonus, "
                                + "def_bonus, stamina_bonus, accuracy_bonus, evasion_bonus, crit_rate_bonus, "
                                + "crit_damage_bonus) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        item.getId(), item.getName(), item.getDescription(), item.getGold(), item.getRequiredLevel(),
                        item.getType().name(), item.getSlot().name(), item.getHpBonus(), item.getAtkBonus(),
                        item.getDefBonus(), item.getStaminaBonus(), item.getAccuracyBonus(), item.getEvasionBonus(),
                        item.getCritRateBonus(), item.getCritDamageBonus());
                log.info("Inserted missing Inventory catalog row id={} name={}", item.getId(), item.getName());
            } catch (DuplicateKeyException exception) {
                // Another monolith instance inserted this primary key during startup.
            }
        }
    }

    private void validateCatalog() {
        List<ItemDefinition> items = catalog.getItems();
        if (items == null || items.isEmpty()) {
            throw new IllegalStateException("Inventory YAML catalog must contain at least one item");
        }
        Set<Long> ids = new HashSet<>();
        for (ItemDefinition item : items) {
            if (item == null || item.getId() == null || item.getId() <= 0 || !ids.add(item.getId())
                    || item.getName() == null || item.getName().isBlank()
                    || item.getDescription() == null || item.getDescription().isBlank()
                    || item.getGold() == null || item.getGold() < 0
                    || item.getRequiredLevel() == null || item.getRequiredLevel() < 0
                    || item.getType() == null || item.getSlot() == null
                    || item.getHpBonus() == null || item.getAtkBonus() == null || item.getDefBonus() == null
                    || item.getStaminaBonus() == null || item.getAccuracyBonus() == null
                    || item.getEvasionBonus() == null || item.getCritRateBonus() == null
                    || !Float.isFinite(item.getCritRateBonus()) || item.getCritDamageBonus() == null
                    || !Float.isFinite(item.getCritDamageBonus())) {
                throw new IllegalStateException("Inventory YAML catalog contains an invalid or duplicate item definition");
            }
        }
    }
}
