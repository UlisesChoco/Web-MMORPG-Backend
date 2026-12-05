package com.chocolatada.webmmorpg.tower.entity;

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
@Table(name = "tower_player_progress", catalog = "tower")
public class TowerPlayerProgressEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tower_id", nullable = false)
    private TowerEntity tower;
    @Column(name = "player_id", nullable = false)
    private Long playerId;

    protected TowerPlayerProgressEntity() {}
    public TowerPlayerProgressEntity(TowerEntity tower, Long playerId) { this.tower = tower; this.playerId = playerId; }
    public Long getId() { return id; }
    public TowerEntity getTower() { return tower; }
    public Long getPlayerId() { return playerId; }
    public void setTower(TowerEntity tower) { this.tower = tower; }
}
