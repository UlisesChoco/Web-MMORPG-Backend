package com.chocolatada.webmmorpg.combat.api;

import java.util.List;

public final class CombatViews {
    private CombatViews() {}

    public record Action(String turnAction, String turnResult, int damage, boolean critical) {}
    public record State(int hp, int stamina, int accuracy, int evasion) {}
    public record Turn(int turnNumber, Action playerAction, Action enemyAction,
                       State playerStateAfter, State enemyStateAfter) {}
    public record Loot(int gold, int experience, Long itemId) {}
    public record Result(long combatId, boolean wasFatal, int totalTurns, List<Turn> turns, Loot loot) {}
    public record HistoryItem(long enemyId, boolean wasFatal, String date, int totalTurns) {}
    public record HistoryPage(List<HistoryItem> combats, int page, int limit, long totalElements) {}
    public record WinCount(long winCount) {}
    public record RecentCombat(long combatId, String playerName, int playerLevel, long enemyId,
                               boolean wasFatal, String date, int totalTurns) {}
    public record RecentCombatsPage(List<RecentCombat> combats, int page, int limit, long totalElements) {}
    public record Replay(List<Turn> turns) {}
    public record RecentFatality(long combatId, String playerName, int playerLevel,
                                 long enemyId, String date, int totalTurns) {}
    public record RecentFatalitiesPage(List<RecentFatality> fatalities, int page, int limit, long totalElements) {}
}
