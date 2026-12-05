package com.chocolatada.webmmorpg.combat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "fatal_combat_replay", catalog = "combat")
public class FatalCombatReplayEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "combat_history_id", nullable = false)
    private CombatHistoryEntity combatHistory;
    @Column(name = "turn_log", nullable = false, columnDefinition = "LONGTEXT")
    private String turnLog;

    protected FatalCombatReplayEntity() {}

    public FatalCombatReplayEntity(CombatHistoryEntity combatHistory, String turnLog) {
        this.combatHistory = combatHistory;
        this.turnLog = turnLog;
    }

    public Long getId() { return id; }
    public CombatHistoryEntity getCombatHistory() { return combatHistory; }
    public String getTurnLog() { return turnLog; }
}
