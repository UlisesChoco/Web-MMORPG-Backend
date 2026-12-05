package com.chocolatada.webmmorpg.inventory.entity;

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
@Table(name = "player_inventory_item", catalog = "inventory")
public class PlayerInventoryItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "player_id", nullable = false)
    private Long playerId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private ItemEntity item;
    @Column(name = "equipped", nullable = false)
    private boolean equipped;

    protected PlayerInventoryItemEntity() {}

    public PlayerInventoryItemEntity(Long playerId, ItemEntity item) {
        this.playerId = playerId;
        this.item = item;
        this.equipped = false;
    }

    public Long getId() { return id; }
    public Long getPlayerId() { return playerId; }
    public ItemEntity getItem() { return item; }
    public boolean isEquipped() { return equipped; }
    public void setEquipped(boolean equipped) { this.equipped = equipped; }
}