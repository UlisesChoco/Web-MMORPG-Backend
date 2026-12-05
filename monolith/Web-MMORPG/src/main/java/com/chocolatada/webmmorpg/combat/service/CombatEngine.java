package com.chocolatada.webmmorpg.combat.service;

import com.chocolatada.webmmorpg.combat.api.CombatViews.Action;
import com.chocolatada.webmmorpg.combat.api.CombatViews.State;
import com.chocolatada.webmmorpg.combat.api.CombatViews.Turn;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

@Component
public class CombatEngine {
    private static final int MIN_DAMAGE = 1;
    private static final float STAMINA_DAMAGE_BASE = 0.7f;
    private static final float STAMINA_DAMAGE_WEIGHT = 0.3f;
    private static final float STAMINA_MIN_FACTOR = 0.4f;
    private static final float STAMINA_WEIGHT = 0.6f;
    private static final float EVASION_BASE_FACTOR = 0.6f;
    private static final float EVASION_STAMINA_WEIGHT = 0.4f;
    private static final int BASE_STAMINA_COST = 4;
    private static final float ATK_STAMINA_DIVISOR = 25f;
    private static final float MIN_HIT_CHANCE = 0.05f;
    private static final float MAX_HIT_CHANCE = 0.95f;

    public List<Turn> simulate(Combatant player, Combatant enemy) {
        List<Turn> turns = new ArrayList<>();
        int turnNumber = 1;
        while (player.hp() > 0 && enemy.hp() > 0) {
            Action playerAction = attack(player, enemy);
            Action enemyAction = attack(enemy, player);
            applyDamage(player, enemyAction);
            applyDamage(enemy, playerAction);
            turns.add(new Turn(turnNumber++, playerAction, enemyAction, state(player), state(enemy)));
        }
        return List.copyOf(turns);
    }

    private Action attack(Combatant source, Combatant target) {
        float hitChance = calculateHitChance(source, target);
        boolean hit = ThreadLocalRandom.current().nextFloat() < hitChance;
        boolean critical = false;
        int damage = 0;
        String result = "MISS";

        if (hit) {
            damage = calculateDamage(source, target);
            result = "HIT";
            float critChance = (source.critRate() / 100f) * staminaFactor(source);
            critical = ThreadLocalRandom.current().nextFloat() < critChance;
            if (critical) {
                float critMultiplier = 1f + (source.critDamage() / 100f);
                damage = Math.round(damage * critMultiplier);
                result = "CRITICAL_HIT";
            }
        }

        int cost = Math.round(BASE_STAMINA_COST + (source.atk() / ATK_STAMINA_DIVISOR));
        source.setStamina(Math.max(0, source.stamina() - cost));
        return new Action("BASIC_ATTACK", result, damage, critical);
    }

    private static float calculateHitChance(Combatant source, Combatant target) {
        float effectiveAccuracy = source.accuracy() * staminaFactor(source);
        float effectiveEvasion = target.evasion()
                * (EVASION_BASE_FACTOR + EVASION_STAMINA_WEIGHT * staminaFactor(target));
        float hitChance = effectiveAccuracy / (effectiveAccuracy + effectiveEvasion);
        if (hitChance >= MIN_HIT_CHANCE && hitChance <= MAX_HIT_CHANCE) return hitChance;
        return hitChance < MIN_HIT_CHANCE ? MIN_HIT_CHANCE : MAX_HIT_CHANCE;
    }

    private static int calculateDamage(Combatant source, Combatant target) {
        float atk = source.atk();
        float def = target.def();
        float baseDamage = atk * (atk / (atk + def));
        float staminaDamageFactor = STAMINA_DAMAGE_BASE + STAMINA_DAMAGE_WEIGHT * staminaFactor(source);
        float finalDamage = baseDamage * staminaDamageFactor;
        return Math.max(MIN_DAMAGE, Math.round(finalDamage));
    }

    private static float staminaFactor(Combatant entity) {
        if (entity.maxStamina() <= 0) return STAMINA_MIN_FACTOR;
        float staminaRatio = (float) entity.stamina() / entity.maxStamina();
        staminaRatio = Math.max(0f, Math.min(1f, staminaRatio));
        return STAMINA_MIN_FACTOR + STAMINA_WEIGHT * (float) Math.sqrt(staminaRatio);
    }

    private static void applyDamage(Combatant target, Action action) {
        if (!"MISS".equals(action.turnResult())) {
            target.setHp(Math.max(target.hp() - action.damage(), 0));
        }
    }

    private static State state(Combatant entity) {
        return new State(entity.hp(), entity.stamina(), entity.accuracy(), entity.evasion());
    }
}
