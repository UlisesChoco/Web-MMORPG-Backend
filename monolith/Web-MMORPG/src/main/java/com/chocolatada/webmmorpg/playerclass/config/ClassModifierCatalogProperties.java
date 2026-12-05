package com.chocolatada.webmmorpg.playerclass.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("class-catalog")
public record ClassModifierCatalogProperties(List<ModifierDefinition> modifiers) {
    public record ModifierDefinition(String name, float critRateModifier, float critDamageModifier,
                                     float hpModifier, float atkModifier, float defModifier,
                                     float staminaModifier, float accuracyModifier, float evasionModifier) {}
}
