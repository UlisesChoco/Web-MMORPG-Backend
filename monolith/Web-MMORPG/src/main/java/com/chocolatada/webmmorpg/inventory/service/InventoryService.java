package com.chocolatada.webmmorpg.inventory.service;

import com.chocolatada.webmmorpg.inventory.api.InventoryApiException;
import com.chocolatada.webmmorpg.inventory.api.InventoryViews.EquipmentBonuses;
import com.chocolatada.webmmorpg.inventory.api.InventoryViews.InventoryItemView;
import com.chocolatada.webmmorpg.inventory.api.InventoryViews.InventoryList;
import com.chocolatada.webmmorpg.inventory.api.InventoryViews.ItemList;
import com.chocolatada.webmmorpg.inventory.api.InventoryViews.ItemView;
import com.chocolatada.webmmorpg.inventory.entity.ItemEntity;
import com.chocolatada.webmmorpg.inventory.entity.ItemSlot;
import com.chocolatada.webmmorpg.inventory.entity.PlayerInventoryItemEntity;
import com.chocolatada.webmmorpg.inventory.repository.ItemRepository;
import com.chocolatada.webmmorpg.inventory.repository.PlayerInventoryItemRepository;
import com.chocolatada.webmmorpg.player.api.PlayerApiException;
import com.chocolatada.webmmorpg.player.api.PlayerViews.PlayerView;
import com.chocolatada.webmmorpg.player.service.PlayerService;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService implements InventoryOperations {
    private final PlayerInventoryItemRepository inventoryRepository;
    private final ItemRepository itemRepository;
    private final PlayerService playerService;

    public InventoryService(PlayerInventoryItemRepository inventoryRepository,
                             ItemRepository itemRepository,
                             PlayerService playerService) {
        this.inventoryRepository = inventoryRepository;
        this.itemRepository = itemRepository;
        this.playerService = playerService;
    }

    @Transactional(readOnly = true)
    public InventoryList getPlayerInventory(long playerId, long userId) {
        requireOwnedPlayer(playerId, userId);
        List<InventoryItemView> items = inventoryRepository.findItemsByPlayerId(playerId).stream()
                .map(InventoryItemView::from).toList();
        return new InventoryList(items);
    }

    @Transactional(readOnly = true)
    public InventoryList getEquippedItems(long playerId, long userId) {
        requireOwnedPlayer(playerId, userId);
        List<InventoryItemView> items = inventoryRepository.findEquippedItemsByPlayerId(playerId).stream()
                .map(InventoryItemView::from).toList();
        return new InventoryList(items);
    }

    @Transactional
    public long addItem(long playerId, long userId, long itemId) {
        lockOwnedPlayer(playerId, userId);
        ItemEntity item = findItem(itemId);
        try {
            return inventoryRepository.saveAndFlush(new PlayerInventoryItemEntity(playerId, item)).getId();
        } catch (DataIntegrityViolationException exception) {
            throw new InventoryApiException(HttpStatus.NOT_FOUND, "El item indicado no existe");
        }
    }

    @Transactional
    public void removeItem(long playerId, long userId, long inventoryItemId) {
        lockOwnedPlayer(playerId, userId);
        PlayerInventoryItemEntity entry = findInventoryItem(inventoryItemId);
        ensureEntryBelongsToPlayer(entry, playerId);
        inventoryRepository.delete(entry);
        inventoryRepository.flush();
    }

    @Transactional
    public void equipItem(long playerId, long userId, long inventoryItemId) {
        PlayerView player = lockOwnedPlayer(playerId, userId);
        PlayerInventoryItemEntity entry = findInventoryItem(inventoryItemId);
        ensureEntryBelongsToPlayer(entry, playerId);
        ItemEntity item = entry.getItem();

        if (item.getSlot() == ItemSlot.NONE) {
            throw new InventoryApiException(HttpStatus.CONFLICT, "Este item no se puede equipar");
        }
        if (player.level() < item.getRequiredLevel()) {
            throw new InventoryApiException(HttpStatus.CONFLICT, "El nivel del jugador es insuficiente para equipar este item");
        }
        if (entry.isEquipped()) return;

        List<PlayerInventoryItemEntity> sameSlot = inventoryRepository.findEquippedByPlayerIdAndSlot(
                playerId, item.getSlot());
        for (PlayerInventoryItemEntity currentlyEquipped : sameSlot) {
            currentlyEquipped.setEquipped(false);
        }
        entry.setEquipped(true);
        inventoryRepository.saveAll(sameSlot);
        inventoryRepository.save(entry);
        inventoryRepository.flush();
    }

    @Transactional
    public void unequipItem(long playerId, long userId, long inventoryItemId) {
        lockOwnedPlayer(playerId, userId);
        PlayerInventoryItemEntity entry = findInventoryItem(inventoryItemId);
        ensureEntryBelongsToPlayer(entry, playerId);
        if (!entry.isEquipped()) return;
        entry.setEquipped(false);
        inventoryRepository.saveAndFlush(entry);
    }

    @Transactional(readOnly = true)
    public EquipmentBonuses getEquipmentBonuses(long playerId, long userId) {
        requireOwnedPlayer(playerId, userId);
        return sumEquipmentBonuses(playerId);
    }

    @Transactional(readOnly = true)
    @Override
    public EquipmentBonuses getEquipmentBonusesForCombat(long playerId) {
        return sumEquipmentBonuses(playerId);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    @Override
    public long addLootItem(long playerId, long itemId) {
        ItemEntity item = findItem(itemId);
        return inventoryRepository.saveAndFlush(new PlayerInventoryItemEntity(playerId, item)).getId();
    }

    @Transactional(readOnly = true)
    public ItemList findItemsByRequiredLevel(int requiredLevel, boolean onlyHigherThan, ItemSlot slot) {
        List<ItemEntity> items;
        if (slot == null) {
            items = onlyHigherThan
                    ? itemRepository.findByRequiredLevelGreaterThanEqualOrderByIdAsc(requiredLevel)
                    : itemRepository.findByRequiredLevelLessThanEqualOrderByIdAsc(requiredLevel);
        } else {
            items = onlyHigherThan
                    ? itemRepository.findByRequiredLevelGreaterThanEqualAndSlotOrderByIdAsc(requiredLevel, slot)
                    : itemRepository.findByRequiredLevelLessThanEqualAndSlotOrderByIdAsc(requiredLevel, slot);
        }
        return new ItemList(items.stream().map(ItemView::from).toList());
    }

    private EquipmentBonuses sumEquipmentBonuses(long playerId) {
        long hp = 0;
        long atk = 0;
        long def = 0;
        long stamina = 0;
        long accuracy = 0;
        long evasion = 0;
        double critRate = 0;
        double critDamage = 0;

        for (PlayerInventoryItemEntity entry : inventoryRepository.findEquippedItemsByPlayerId(playerId)) {
            ItemEntity item = entry.getItem();
            hp += item.getHpBonus();
            atk += item.getAtkBonus();
            def += item.getDefBonus();
            stamina += item.getStaminaBonus();
            accuracy += item.getAccuracyBonus();
            evasion += item.getEvasionBonus();
            critRate += item.getCritRateBonus();
            critDamage += item.getCritDamageBonus();
        }
        return new EquipmentBonuses(hp, atk, def, stamina, accuracy, evasion, critRate, critDamage);
    }

    private PlayerView requireOwnedPlayer(long playerId, long userId) {
        try {
            return playerService.getById(playerId, userId);
        } catch (PlayerApiException exception) {
            throw new InventoryApiException(exception.getStatus(), exception.getMessage());
        }
    }

    private PlayerView lockOwnedPlayer(long playerId, long userId) {
        try {
            return playerService.lockForInventoryOperation(playerId, userId);
        } catch (PlayerApiException exception) {
            throw new InventoryApiException(exception.getStatus(), exception.getMessage());
        }
    }

    private ItemEntity findItem(long itemId) {
        return itemRepository.findById(itemId)
                .orElseThrow(() -> new InventoryApiException(HttpStatus.NOT_FOUND, "Item no encontrado"));
    }

    private PlayerInventoryItemEntity findInventoryItem(long inventoryItemId) {
        return inventoryRepository.findById(inventoryItemId)
                .orElseThrow(() -> new InventoryApiException(HttpStatus.NOT_FOUND, "Item de inventario no encontrado"));
    }

    private void ensureEntryBelongsToPlayer(PlayerInventoryItemEntity entry, long playerId) {
        if (entry.getPlayerId() != playerId) {
            throw new InventoryApiException(HttpStatus.FORBIDDEN,
                    "El item de inventario no pertenece al personaje indicado");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean itemExists(long itemId) {
        return itemRepository.existsById(itemId);
    }
}