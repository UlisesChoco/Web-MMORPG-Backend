package com.chocolatada.webmmorpg.inventory.service;

import com.chocolatada.webmmorpg.inventory.api.InventoryViews.EquipmentBonuses;

public interface InventoryOperations {
    EquipmentBonuses getEquipmentBonusesForCombat(long playerId);
    long addLootItem(long playerId, long itemId);
    boolean itemExists(long itemId);
}