package com.chocolatada.webmmorpg.loot.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "loot.catalog")
public class LootCatalogProperties {
    private List<DropDefinition> drops = new ArrayList<>();

    public List<DropDefinition> getDrops() { return drops; }
    public void setDrops(List<DropDefinition> drops) { this.drops = drops; }

    public static class DropDefinition {
        private Long id;
        private Long enemyId;
        private Long itemId;
        private Float probability;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getEnemyId() { return enemyId; }
        public void setEnemyId(Long enemyId) { this.enemyId = enemyId; }
        public Long getItemId() { return itemId; }
        public void setItemId(Long itemId) { this.itemId = itemId; }
        public Float getProbability() { return probability; }
        public void setProbability(Float probability) { this.probability = probability; }
    }
}
