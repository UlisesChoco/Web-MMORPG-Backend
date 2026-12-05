package com.chocolatada.webmmorpg.loot.api;

import java.util.List;

public final class LootViews {
    private LootViews() {}

    public record Drop(Long itemId, Float dropChance) {}
    public record DropTable(List<Drop> dropTable) {}
}
