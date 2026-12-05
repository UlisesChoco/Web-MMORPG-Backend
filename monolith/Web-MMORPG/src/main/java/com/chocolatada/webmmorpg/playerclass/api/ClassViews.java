package com.chocolatada.webmmorpg.playerclass.api;

import com.chocolatada.webmmorpg.playerclass.entity.PlayerClassEntity;
import com.chocolatada.webmmorpg.playerclass.entity.PlayerClassModifierEntity;

public final class ClassViews {
    private ClassViews() {}

    public record ClassView(Long id, String name, String description, float critRate, float critDamage,
                            int hp, int atk, int def, int stamina, int accuracy, int evasion) {
        public static ClassView from(PlayerClassEntity value) {
            return new ClassView(value.getId(), value.getName(), value.getDescription(), value.getCritRate(),
                    value.getCritDamage(), value.getHp(), value.getAtk(), value.getDef(), value.getStamina(),
                    value.getAccuracy(), value.getEvasion());
        }
    }

    public record ModifierView(Long id, float critRateModifier, float critDamageModifier,
                               float hpModifier, float atkModifier, float defModifier,
                               float staminaModifier, float accuracyModifier, float evasionModifier) {
        public static ModifierView from(PlayerClassModifierEntity value) {
            return new ModifierView(value.getId(), value.getCritRateModifier(), value.getCritDamageModifier(),
                    value.getHpModifier(), value.getAtkModifier(), value.getDefModifier(),
                    value.getStaminaModifier(), value.getAccuracyModifier(), value.getEvasionModifier());
        }
    }

    public record ScaledStatsView(int hp, int atk, int def, int stamina, int accuracy, int evasion,
                                  int critRate, int critDamage) {}
}
