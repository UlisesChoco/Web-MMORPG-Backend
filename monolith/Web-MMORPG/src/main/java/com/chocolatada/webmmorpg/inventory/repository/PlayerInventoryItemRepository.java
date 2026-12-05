package com.chocolatada.webmmorpg.inventory.repository;

import com.chocolatada.webmmorpg.inventory.entity.ItemSlot;
import com.chocolatada.webmmorpg.inventory.entity.PlayerInventoryItemEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlayerInventoryItemRepository extends JpaRepository<PlayerInventoryItemEntity, Long> {
    @Query("SELECT inventoryItem FROM PlayerInventoryItemEntity inventoryItem "
            + "JOIN FETCH inventoryItem.item WHERE inventoryItem.playerId = :playerId "
            + "ORDER BY inventoryItem.id ASC")
    List<PlayerInventoryItemEntity> findItemsByPlayerId(@Param("playerId") Long playerId);

    @Query("SELECT inventoryItem FROM PlayerInventoryItemEntity inventoryItem "
            + "JOIN FETCH inventoryItem.item WHERE inventoryItem.playerId = :playerId "
            + "AND inventoryItem.equipped = true ORDER BY inventoryItem.id ASC")
    List<PlayerInventoryItemEntity> findEquippedItemsByPlayerId(@Param("playerId") Long playerId);

    @Query("SELECT inventoryItem FROM PlayerInventoryItemEntity inventoryItem "
            + "JOIN FETCH inventoryItem.item WHERE inventoryItem.playerId = :playerId "
            + "AND inventoryItem.equipped = true AND inventoryItem.item.slot = :slot "
            + "ORDER BY inventoryItem.id ASC")
    List<PlayerInventoryItemEntity> findEquippedByPlayerIdAndSlot(
            @Param("playerId") Long playerId, @Param("slot") ItemSlot slot);
}