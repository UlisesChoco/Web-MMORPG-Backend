package com.chocolatada.webmmorpg.loot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "enemy_item_drop", catalog = "loot")
public class EnemyItemDropEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "enemy_id", nullable = false)
    private Long enemyId;

    @Column(name = "item_id")
    private Long itemId;

    @Column(name = "probability", nullable = false)
    private Float probability;

    protected EnemyItemDropEntity() {}

    public EnemyItemDropEntity(Long id, Long enemyId, Long itemId, Float probability) {
        this.id = id;
        this.enemyId = enemyId;
        this.itemId = itemId;
        this.probability = probability;
    }

    public Long getId() { return id; }
    public Long getEnemyId() { return enemyId; }
    public Long getItemId() { return itemId; }
    public Float getProbability() { return probability; }
}
