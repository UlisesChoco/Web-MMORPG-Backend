package com.chocolatada.webmmorpg.player.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "player_class", catalog = "player")
public class PlayerEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false)
    private Long userId;
    @Column(name = "class_id", nullable = false)
    private Long classId;
    @Column(name = "name", nullable = false)
    private String name;
    @Column(name = "alive", nullable = false)
    private boolean alive;
    @Column(name = "gold", nullable = false)
    private int gold;
    @Column(name = "level", nullable = false)
    private int level;
    @Column(name = "experience", nullable = false)
    private int experience;
    @Column(name = "experience_limit", nullable = false)
    private int experienceLimit;
    @Column(name = "free_stat_points", nullable = false)
    private int freeStatPoints;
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

    protected PlayerEntity() {}

    public PlayerEntity(long userId, long classId, String name) {
        this.userId = userId;
        this.classId = classId;
        this.name = name;
        this.alive = true;
        this.gold = 0;
        this.level = 1;
        this.experience = 0;
        this.experienceLimit = 154;
        this.freeStatPoints = 0;
        this.hpBonus = 0;
        this.atkBonus = 0;
        this.defBonus = 0;
        this.staminaBonus = 0;
        this.accuracyBonus = 0;
        this.evasionBonus = 0;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getClassId() { return classId; }
    public String getName() { return name; }
    public boolean isAlive() { return alive; }
    public int getGold() { return gold; }
    public int getLevel() { return level; }
    public int getExperience() { return experience; }
    public int getExperienceLimit() { return experienceLimit; }
    public int getFreeStatPoints() { return freeStatPoints; }
    public int getHpBonus() { return hpBonus; }
    public int getAtkBonus() { return atkBonus; }
    public int getDefBonus() { return defBonus; }
    public int getStaminaBonus() { return staminaBonus; }
    public int getAccuracyBonus() { return accuracyBonus; }
    public int getEvasionBonus() { return evasionBonus; }
    public void setName(String value) { name = value; }
    public void setAlive(boolean value) { alive = value; }
    public void setGold(int value) { gold = value; }
    public void setLevel(int value) { level = value; }
    public void setExperience(int value) { experience = value; }
    public void setExperienceLimit(int value) { experienceLimit = value; }
    public void setFreeStatPoints(int value) { freeStatPoints = value; }
    public void setHpBonus(int value) { hpBonus = value; }
    public void setAtkBonus(int value) { atkBonus = value; }
    public void setDefBonus(int value) { defBonus = value; }
    public void setStaminaBonus(int value) { staminaBonus = value; }
    public void setAccuracyBonus(int value) { accuracyBonus = value; }
    public void setEvasionBonus(int value) { evasionBonus = value; }
}
