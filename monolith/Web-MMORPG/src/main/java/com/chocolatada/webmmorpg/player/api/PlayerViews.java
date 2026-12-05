package com.chocolatada.webmmorpg.player.api;

import com.chocolatada.webmmorpg.player.entity.PlayerEntity;
import java.util.List;

public final class PlayerViews {
    private PlayerViews() {}

    public record PlayerView(Long id, Long userId, Long classId, String name, boolean alive, int gold,
                             int level, int experience, int experienceLimit, int freeStatPoints,
                             int hpBonus, int atkBonus, int defBonus, int staminaBonus,
                             int accuracyBonus, int evasionBonus) {
        public static PlayerView from(PlayerEntity p) {
            return new PlayerView(p.getId(), p.getUserId(), p.getClassId(), p.getName(), p.isAlive(), p.getGold(),
                    p.getLevel(), p.getExperience(), p.getExperienceLimit(), p.getFreeStatPoints(), p.getHpBonus(),
                    p.getAtkBonus(), p.getDefBonus(), p.getStaminaBonus(), p.getAccuracyBonus(), p.getEvasionBonus());
        }
    }

    public record RankingItem(Long id, Long classId, String name, boolean alive, int gold, int level,
                              int experience, int experienceLimit, int freeStatPoints,
                              int hpBonus, int atkBonus, int defBonus, int staminaBonus,
                              int accuracyBonus, int evasionBonus) {
        public static RankingItem from(PlayerEntity p) {
            return new RankingItem(p.getId(), p.getClassId(), p.getName(), p.isAlive(), p.getGold(), p.getLevel(),
                    p.getExperience(), p.getExperienceLimit(), p.getFreeStatPoints(), p.getHpBonus(), p.getAtkBonus(),
                    p.getDefBonus(), p.getStaminaBonus(), p.getAccuracyBonus(), p.getEvasionBonus());
        }
    }

    public record RankingView(List<RankingItem> items, int page, int limit, long total) {}
}
