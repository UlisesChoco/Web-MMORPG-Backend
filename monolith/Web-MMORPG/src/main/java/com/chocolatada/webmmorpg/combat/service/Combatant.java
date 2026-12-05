package com.chocolatada.webmmorpg.combat.service;

public final class Combatant {
    private final float critRate;
    private final float critDamage;
    private final int atk;
    private final int def;
    private final int maxHp;
    private final int maxStamina;
    private final int accuracy;
    private final int evasion;
    private int hp;
    private int stamina;

    public Combatant(float critRate, float critDamage, int hp, int atk, int def,
                     int stamina, int accuracy, int evasion) {
        this.critRate = critRate;
        this.critDamage = critDamage;
        this.hp = hp;
        this.maxHp = hp;
        this.atk = atk;
        this.def = def;
        this.stamina = stamina;
        this.maxStamina = stamina;
        this.accuracy = accuracy;
        this.evasion = evasion;
    }

    public float critRate() { return critRate; }
    public float critDamage() { return critDamage; }
    public int atk() { return atk; }
    public int def() { return def; }
    public int hp() { return hp; }
    public int stamina() { return stamina; }
    public int maxStamina() { return maxStamina; }
    public int accuracy() { return accuracy; }
    public int evasion() { return evasion; }
    public void setHp(int hp) { this.hp = hp; }
    public void setStamina(int stamina) { this.stamina = stamina; }
}
