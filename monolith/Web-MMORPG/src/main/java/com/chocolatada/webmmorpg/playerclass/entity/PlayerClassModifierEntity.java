package com.chocolatada.webmmorpg.playerclass.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "player_class_modifier", catalog = "class",
        uniqueConstraints = @UniqueConstraint(name = "uq_player_class_modifier_class", columnNames = "player_class_id"))
public class PlayerClassModifierEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_class_id", nullable = false)
    private PlayerClassEntity playerClass;

    @Column(name = "crit_rate_modifier", nullable = false)
    private float critRateModifier;
    @Column(name = "crit_damage_modifier", nullable = false)
    private float critDamageModifier;
    @Column(name = "hp_modifier", nullable = false)
    private float hpModifier;
    @Column(name = "atk_modifier", nullable = false)
    private float atkModifier;
    @Column(name = "def_modifier", nullable = false)
    private float defModifier;
    @Column(name = "stamina_modifier", nullable = false)
    private float staminaModifier;
    @Column(name = "accuracy_modifier", nullable = false)
    private float accuracyModifier;
    @Column(name = "evasion_modifier", nullable = false)
    private float evasionModifier;

    protected PlayerClassModifierEntity() {}

    public PlayerClassModifierEntity(PlayerClassEntity playerClass, float critRateModifier,
                                     float critDamageModifier, float hpModifier, float atkModifier,
                                     float defModifier, float staminaModifier, float accuracyModifier,
                                     float evasionModifier) {
        this.playerClass = playerClass;
        this.critRateModifier = critRateModifier;
        this.critDamageModifier = critDamageModifier;
        this.hpModifier = hpModifier;
        this.atkModifier = atkModifier;
        this.defModifier = defModifier;
        this.staminaModifier = staminaModifier;
        this.accuracyModifier = accuracyModifier;
        this.evasionModifier = evasionModifier;
    }

    public Long getId() { return id; }
    public PlayerClassEntity getPlayerClass() { return playerClass; }
    public float getCritRateModifier() { return critRateModifier; }
    public float getCritDamageModifier() { return critDamageModifier; }
    public float getHpModifier() { return hpModifier; }
    public float getAtkModifier() { return atkModifier; }
    public float getDefModifier() { return defModifier; }
    public float getStaminaModifier() { return staminaModifier; }
    public float getAccuracyModifier() { return accuracyModifier; }
    public float getEvasionModifier() { return evasionModifier; }
}
