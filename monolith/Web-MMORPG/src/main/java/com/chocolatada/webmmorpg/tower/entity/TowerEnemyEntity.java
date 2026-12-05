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
@Table(name = "tower_enemy", catalog = "tower")
public class TowerEnemyEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tower_id", nullable = false)
    private TowerEntity tower;
    @Column(name = "enemy_id", nullable = false)
    private Long enemyId;

    protected TowerEnemyEntity() {}
    public Long getId() { return id; }
    public TowerEntity getTower() { return tower; }
    public Long getEnemyId() { return enemyId; }
}
