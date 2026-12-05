package com.chocolatada.webmmorpg.loot.service;

/** Internal Loot operations consumed by modules such as Combat. */
public interface LootOperations {
    LootRollResult rollEnemyLoot(long enemyId);
}
