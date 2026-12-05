package com.chocolatada.webmmorpg.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "item", catalog = "inventory")
public class ItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "name", nullable = false)
    private String name;
    @Column(name = "description", nullable = false)
    private String description;
    @Column(name = "gold", nullable = false)
    private int gold;
    @Column(name = "required_level", nullable = false)
    private int requiredLevel;
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private ItemType type;
    @Enumerated(EnumType.STRING)
    @Column(name = "slot", nullable = false)
    private ItemSlot slot;
    @Column(name = "hp_bonus", nullable = false)
    private int hpBonus;
    @Column(name = "atk_bonus", nullable = false)
    private int atkBonus;
    @Column(name = "def_bonus", nullable = false)
    private int defBonus;
    @Column(name = "stamina_bonus", nullable = false)
    private int staminaBonus;
    @Column(name = "accuracy_bonus", nullable = false)
    private int accuracyBonus;
    @Column(name = "evasion_bonus", nullable = false)
    private int evasionBonus;
    @Column(name = "crit_rate_bonus", nullable = false)
    private float critRateBonus;
    @Column(name = "crit_damage_bonus", nullable = false)
    private float critDamageBonus;

    protected ItemEntity() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getGold() { return gold; }
    public int getRequiredLevel() { return requiredLevel; }
    public ItemType getType() { return type; }
    public ItemSlot getSlot() { return slot; }
    public int getHpBonus() { return hpBonus; }
    public int getAtkBonus() { return atkBonus; }
    public int getDefBonus() { return defBonus; }
    public int getStaminaBonus() { return staminaBonus; }
    public int getAccuracyBonus() { return accuracyBonus; }
    public int getEvasionBonus() { return evasionBonus; }
    public float getCritRateBonus() { return critRateBonus; }
    public float getCritDamageBonus() { return critDamageBonus; }
}