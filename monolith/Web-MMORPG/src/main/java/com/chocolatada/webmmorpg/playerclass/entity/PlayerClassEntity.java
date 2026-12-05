package com.chocolatada.webmmorpg.playerclass.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "player_class", catalog = "class")
public class PlayerClassEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true)
    private String name;
    @Column(name = "description", nullable = false)
    private String description;
    @Column(name = "crit_rate", nullable = false)
    private float critRate;
    @Column(name = "crit_damage", nullable = false)
    private float critDamage;
    @Column(name = "hp", nullable = false)
    private int hp;
    @Column(name = "atk", nullable = false)
    private int atk;
    @Column(name = "def", nullable = false)
    private int def;
    @Column(name = "stamina", nullable = false)
    private int stamina;
    @Column(name = "accuracy", nullable = false)
    private int accuracy;
    @Column(name = "evasion", nullable = false)
    private int evasion;

    protected PlayerClassEntity() {}

    public PlayerClassEntity(String name, String description, float critRate, float critDamage,
                             int hp, int atk, int def, int stamina, int accuracy, int evasion) {
        this.name = name;
        this.description = description;
        this.critRate = critRate;
        this.critDamage = critDamage;
        this.hp = hp;
        this.atk = atk;
        this.def = def;
        this.stamina = stamina;
        this.accuracy = accuracy;
        this.evasion = evasion;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public float getCritRate() { return critRate; }
    public float getCritDamage() { return critDamage; }
    public int getHp() { return hp; }
    public int getAtk() { return atk; }
    public int getDef() { return def; }
    public int getStamina() { return stamina; }
    public int getAccuracy() { return accuracy; }
    public int getEvasion() { return evasion; }
}
