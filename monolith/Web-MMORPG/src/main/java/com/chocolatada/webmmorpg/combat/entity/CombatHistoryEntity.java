package com.chocolatada.webmmorpg.combat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "combat_history", catalog = "combat")
public class CombatHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "player_id", nullable = false)
    private Long playerId;
    @Column(name = "enemy_id", nullable = false)
    private Long enemyId;
    @Column(name = "total_turns", nullable = false)
    private int totalTurns;
    @Column(name = "was_fatal", nullable = false)
    private boolean wasFatal;
    @Column(name = "date", nullable = false)
    private LocalDate date;

    protected CombatHistoryEntity() {}

    public CombatHistoryEntity(long playerId, long enemyId, int totalTurns, boolean wasFatal, LocalDate date) {
        this.playerId = playerId;
        this.enemyId = enemyId;
        this.totalTurns = totalTurns;
        this.wasFatal = wasFatal;
        this.date = date;
    }

    public Long getId() { return id; }
    public Long getPlayerId() { return playerId; }
    public Long getEnemyId() { return enemyId; }
    public int getTotalTurns() { return totalTurns; }
    public boolean isWasFatal() { return wasFatal; }
    public LocalDate getDate() { return date; }
}
