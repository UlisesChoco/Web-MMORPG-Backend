package com.chocolatada.webmmorpg.loot.service;

public record LootRollResult(boolean dropped, Long itemId) {
    public LootRollResult {
        if (dropped != (itemId != null)) {
            throw new IllegalArgumentException("dropped must match whether itemId is present");
        }
    }

    public static LootRollResult dropped(long itemId) { return new LootRollResult(true, itemId); }
    public static LootRollResult noDrop() { return new LootRollResult(false, null); }
}
