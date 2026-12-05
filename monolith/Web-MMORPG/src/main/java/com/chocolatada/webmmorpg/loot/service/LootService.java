package com.chocolatada.webmmorpg.loot.service;

import com.chocolatada.webmmorpg.inventory.service.InventoryOperations;
import com.chocolatada.webmmorpg.loot.api.LootApiException;
import com.chocolatada.webmmorpg.loot.api.LootViews.Drop;
import com.chocolatada.webmmorpg.loot.api.LootViews.DropTable;
import com.chocolatada.webmmorpg.loot.entity.EnemyItemDropEntity;
import com.chocolatada.webmmorpg.loot.repository.EnemyItemDropRepository;
import com.chocolatada.webmmorpg.world.api.WorldApiException;
import com.chocolatada.webmmorpg.world.service.WorldOperations;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LootService implements LootOperations {
    private final EnemyItemDropRepository repository;
    private final InventoryOperations inventory;
    private final WorldOperations world;

    public LootService(EnemyItemDropRepository repository, InventoryOperations inventory, WorldOperations world) {
        this.repository = repository;
        this.inventory = inventory;
        this.world = world;
    }

    @Transactional(readOnly = true)
    public DropTable getEnemyDropTable(long enemyId) {
        List<EnemyItemDropEntity> rows = findValidatedRows(enemyId);
        return new DropTable(rows.stream().map(row -> new Drop(row.getItemId(), row.getProbability())).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public LootRollResult rollEnemyLoot(long enemyId) {
        List<EnemyItemDropEntity> rows = findValidatedRows(enemyId);
        double sample = ThreadLocalRandom.current().nextDouble();
        double cumulative = 0;
        for (EnemyItemDropEntity row : rows) {
            if (row.getItemId() == null) continue;
            cumulative += row.getProbability();
            if (sample < cumulative) return LootRollResult.dropped(row.getItemId());
        }
        return LootRollResult.noDrop();
    }

    private List<EnemyItemDropEntity> findValidatedRows(long enemyId) {
        ensureEnemyExists(enemyId);
        List<EnemyItemDropEntity> rows = repository.findByEnemyIdOrderByIdAsc(enemyId);
        if (rows.isEmpty()) throw notFound("El enemigo no tiene una tabla de drops");
        validatePersistedTable(rows);
        return rows;
    }

    private void ensureEnemyExists(long enemyId) {
        try {
            world.getEnemyForModule(enemyId);
        } catch (WorldApiException exception) {
            if (exception.getStatus() == HttpStatus.NOT_FOUND) {
                throw notFound("Enemigo no encontrado");
            }
            throw exception;
        }
    }

    private void validatePersistedTable(List<EnemyItemDropEntity> rows) {
        BigDecimal itemSum = BigDecimal.ZERO;
        int noDropRows = 0;
        EnemyItemDropEntity noDrop = null;
        for (EnemyItemDropEntity row : rows) {
            Float chance = row.getProbability();
            if (chance == null || !Float.isFinite(chance) || chance < 0 || chance > 1) {
                throw new IllegalStateException("Persisted Loot table contains an invalid dropChance");
            }
            if (row.getItemId() == null) {
                noDropRows++;
                noDrop = row;
            } else {
                if (row.getItemId() <= 0) throw new IllegalStateException("Persisted Loot table contains an invalid itemId");
                if (!inventory.itemExists(row.getItemId())) throw notFound("La tabla referencia un item inexistente");
                itemSum = itemSum.add(new BigDecimal(Float.toString(chance)));
            }
        }
        if (itemSum.compareTo(BigDecimal.ONE) > 0 || noDropRows != 1) {
            throw new IllegalStateException("Persisted Loot table has invalid probabilities or no-drop row cardinality");
        }
        BigDecimal expectedResidual = BigDecimal.ONE.subtract(itemSum);
        BigDecimal configuredResidual = new BigDecimal(Float.toString(noDrop.getProbability()));
        if (expectedResidual.compareTo(configuredResidual) != 0) {
            throw new IllegalStateException("Persisted Loot no-drop probability does not match the residual");
        }
    }

    private static LootApiException notFound(String message) {
        return new LootApiException(HttpStatus.NOT_FOUND, message);
    }
}
