package com.chocolatada.webmmorpg.player.service;

public record PlayerCombatSnapshot(Long id, Long userId, Long classId, String name, boolean alive,
                                   int gold, int level, int experience, int experienceLimit,
                                   int freeStatPoints, int hpBonus, int atkBonus, int defBonus,
                                   int staminaBonus, int accuracyBonus, int evasionBonus) {}
