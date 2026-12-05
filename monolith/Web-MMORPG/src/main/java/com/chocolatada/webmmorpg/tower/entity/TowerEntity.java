package com.chocolatada.webmmorpg.tower.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tower", catalog = "tower")
public class TowerEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "floor", nullable = false)
    private int floor;
    @Column(name = "level_range", nullable = false)
    private String levelRange;

    protected TowerEntity() {}
    public Long getId() { return id; }
    public int getFloor() { return floor; }
    public String getLevelRange() { return levelRange; }
}
