package com.chocolatada.webmmorpg.inventory.repository;

import com.chocolatada.webmmorpg.inventory.entity.ItemEntity;
import com.chocolatada.webmmorpg.inventory.entity.ItemSlot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemRepository extends JpaRepository<ItemEntity, Long> {
    List<ItemEntity> findByRequiredLevelGreaterThanEqualOrderByIdAsc(int requiredLevel);
    List<ItemEntity> findByRequiredLevelLessThanEqualOrderByIdAsc(int requiredLevel);
    List<ItemEntity> findByRequiredLevelGreaterThanEqualAndSlotOrderByIdAsc(int requiredLevel, ItemSlot slot);
    List<ItemEntity> findByRequiredLevelLessThanEqualAndSlotOrderByIdAsc(int requiredLevel, ItemSlot slot);
}