package com.chocolatada.webmmorpg.inventory.api;

import com.chocolatada.webmmorpg.inventory.entity.ItemEntity;
import com.chocolatada.webmmorpg.inventory.entity.PlayerInventoryItemEntity;
import java.util.List;

public final class InventoryViews {
    private InventoryViews() {}

    public record InventoryItemView(Long inventoryItemId, String name, String description, int gold,
            int requiredLevel, String type, String slot, int hpBonus, int atkBonus, int defBonus,
            int staminaBonus, int accuracyBonus, int evasionBonus, float critRateBonus,
            float critDamageBonus, boolean equipped) {
        public static InventoryItemView from(PlayerInventoryItemEntity entry) {
            ItemEntity item = entry.getItem();
            return new InventoryItemView(entry.getId(), item.getName(), item.getDescription(), item.getGold(),
                    item.getRequiredLevel(), item.getType().name(), item.getSlot().name(), item.getHpBonus(),
                    item.getAtkBonus(), item.getDefBonus(), item.getStaminaBonus(), item.getAccuracyBonus(),
                    item.getEvasionBonus(), item.getCritRateBonus(), item.getCritDamageBonus(), entry.isEquipped());
        }
    }

    public record ItemView(Long id, String name, String description, int gold, int requiredLevel, String type,
            String slot, int hpBonus, int atkBonus, int defBonus, int staminaBonus, int accuracyBonus,
            int evasionBonus, float critRateBonus, float critDamageBonus) {
        public static ItemView from(ItemEntity item) {
            return new ItemView(item.getId(), item.getName(), item.getDescription(), item.getGold(),
                    item.getRequiredLevel(), item.getType().name(), item.getSlot().name(), item.getHpBonus(),
                    item.getAtkBonus(), item.getDefBonus(), item.getStaminaBonus(), item.getAccuracyBonus(),
                    item.getEvasionBonus(), item.getCritRateBonus(), item.getCritDamageBonus());
        }
    }

    public record ItemList(List<ItemView> items) {}
    public record InventoryList(List<InventoryItemView> items) {}
    public record EquipmentBonuses(long hp, long atk, long def, long stamina, long accuracy, long evasion,
            double critRate, double critDamage) {}
}