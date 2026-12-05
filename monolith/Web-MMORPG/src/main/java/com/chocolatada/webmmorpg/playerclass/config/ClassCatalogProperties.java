package com.chocolatada.webmmorpg.playerclass.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("game")
public record ClassCatalogProperties(List<ClassDefinition> classes) {
    public record ClassDefinition(String name, String description, float critRate, float critDamage,
                                  int hp, int atk, int def, int stamina, int accuracy, int evasion) {}
}
