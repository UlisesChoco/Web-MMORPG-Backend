package com.chocolatada.webmmorpg.inventory.config;

import com.chocolatada.webmmorpg.inventory.entity.ItemSlot;
import com.chocolatada.webmmorpg.inventory.entity.ItemType;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "inventory.catalog")
public class InventoryCatalogProperties {
    private List<ItemDefinition> items = new ArrayList<>();

    public List<ItemDefinition> getItems() { return items; }
    public void setItems(List<ItemDefinition> items) { this.items = items; }

    public static class ItemDefinition {
        private Long id;
        private String name;
        private String description;
        private Integer gold;
        private Integer requiredLevel;
        private ItemType type;
        private ItemSlot slot;
        private Integer hpBonus;
        private Integer atkBonus;
        private Integer defBonus;
        private Integer staminaBonus;
        private Integer accuracyBonus;
        private Integer evasionBonus;
        private Float critRateBonus;
        private Float critDamageBonus;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Integer getGold() { return gold; }
        public void setGold(Integer gold) { this.gold = gold; }
        public Integer getRequiredLevel() { return requiredLevel; }
        public void setRequiredLevel(Integer requiredLevel) { this.requiredLevel = requiredLevel; }
        public ItemType getType() { return type; }
        public void setType(ItemType type) { this.type = type; }
        public ItemSlot getSlot() { return slot; }
        public void setSlot(ItemSlot slot) { this.slot = slot; }
        public Integer getHpBonus() { return hpBonus; }
        public void setHpBonus(Integer hpBonus) { this.hpBonus = hpBonus; }
        public Integer getAtkBonus() { return atkBonus; }
        public void setAtkBonus(Integer atkBonus) { this.atkBonus = atkBonus; }
        public Integer getDefBonus() { return defBonus; }
        public void setDefBonus(Integer defBonus) { this.defBonus = defBonus; }
        public Integer getStaminaBonus() { return staminaBonus; }
        public void setStaminaBonus(Integer staminaBonus) { this.staminaBonus = staminaBonus; }
        public Integer getAccuracyBonus() { return accuracyBonus; }
        public void setAccuracyBonus(Integer accuracyBonus) { this.accuracyBonus = accuracyBonus; }
        public Integer getEvasionBonus() { return evasionBonus; }
        public void setEvasionBonus(Integer evasionBonus) { this.evasionBonus = evasionBonus; }
        public Float getCritRateBonus() { return critRateBonus; }
        public void setCritRateBonus(Float critRateBonus) { this.critRateBonus = critRateBonus; }
        public Float getCritDamageBonus() { return critDamageBonus; }
        public void setCritDamageBonus(Float critDamageBonus) { this.critDamageBonus = critDamageBonus; }
    }
}