package com.chocolatada.webmmorpg.inventory.api;

import com.chocolatada.webmmorpg.inventory.api.InventoryViews.EquipmentBonuses;
import com.chocolatada.webmmorpg.inventory.api.InventoryViews.InventoryList;
import com.chocolatada.webmmorpg.inventory.api.InventoryViews.ItemList;
import com.chocolatada.webmmorpg.inventory.entity.ItemSlot;
import com.chocolatada.webmmorpg.inventory.service.InventoryService;
import com.chocolatada.webmmorpg.shared.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InventoryController {
    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/players/{playerId}/inventory")
    public ApiResponse<InventoryList> getInventory(
            @PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId) {
        return ApiResponse.success(inventoryService.getPlayerInventory(parsePositiveId(playerId, "playerId"), userId),
                "Inventario obtenido");
    }

    @GetMapping("/players/{playerId}/inventory/equipped-items")
    public ApiResponse<InventoryList> getEquippedItems(
            @PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId) {
        return ApiResponse.success(inventoryService.getEquippedItems(parsePositiveId(playerId, "playerId"), userId),
                "Items equipados obtenidos");
    }

    @PostMapping("/players/{playerId}/inventory/items")
    public ResponseEntity<ApiResponse<Map<String, Long>>> addItem(
            @PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId,
            @Valid @RequestBody AddInventoryItemRequest request) {
        long inventoryItemId = inventoryService.addItem(parsePositiveId(playerId, "playerId"),
                userId, request.getItemId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(Map.of("inventoryItemId", inventoryItemId), "Item agregado al inventario"));
    }

    @DeleteMapping("/players/{playerId}/inventory/items/{inventoryItemId}")
    public ApiResponse<Void> removeItem(
            @PathVariable String playerId,
            @PathVariable String inventoryItemId,
            @RequestAttribute("authenticatedUserId") Long userId) {
        inventoryService.removeItem(parsePositiveId(playerId, "playerId"), userId,
                parsePositiveId(inventoryItemId, "inventoryItemId"));
        return ApiResponse.<Void>success(null, "Item removido del inventario");
    }

    @PutMapping("/players/{playerId}/inventory/items/{inventoryItemId}/equipment")
    public ApiResponse<Void> equipItem(
            @PathVariable String playerId,
            @PathVariable String inventoryItemId,
            @RequestAttribute("authenticatedUserId") Long userId) {
        inventoryService.equipItem(parsePositiveId(playerId, "playerId"), userId,
                parsePositiveId(inventoryItemId, "inventoryItemId"));
        return ApiResponse.<Void>success(null, "Item equipado");
    }

    @DeleteMapping("/players/{playerId}/inventory/items/{inventoryItemId}/equipment")
    public ApiResponse<Void> unequipItem(
            @PathVariable String playerId,
            @PathVariable String inventoryItemId,
            @RequestAttribute("authenticatedUserId") Long userId) {
        inventoryService.unequipItem(parsePositiveId(playerId, "playerId"), userId,
                parsePositiveId(inventoryItemId, "inventoryItemId"));
        return ApiResponse.<Void>success(null, "Item desequipado");
    }

    @GetMapping("/players/{playerId}/inventory/equipment-bonuses")
    public ApiResponse<EquipmentBonuses> getEquipmentBonuses(
            @PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId) {
        return ApiResponse.success(inventoryService.getEquipmentBonuses(
                parsePositiveId(playerId, "playerId"), userId), "Bonos de equipo obtenidos");
    }

    @GetMapping("/items")
    public ApiResponse<ItemList> listItems(
            @RequestParam String requiredLevel,
            @RequestParam String onlyHigherThan,
            @RequestParam(required = false) String slot) {
        int level = parseNonNegativeInteger(requiredLevel, "requiredLevel");
        boolean onlyHigher = parseStrictBoolean(onlyHigherThan, "onlyHigherThan");
        ItemSlot parsedSlot = parseSlot(slot);
        return ApiResponse.success(inventoryService.findItemsByRequiredLevel(level, onlyHigher, parsedSlot),
                "Items obtenidos");
    }

    private static long parsePositiveId(String raw, String field) {
        if (raw == null || !raw.matches("\\d+")) {
            throw new InventoryApiException(HttpStatus.BAD_REQUEST, field + " debe ser un entero positivo");
        }
        try {
            long value = Long.parseLong(raw);
            if (value <= 0) throw new InventoryApiException(HttpStatus.BAD_REQUEST, field + " debe ser positivo");
            return value;
        } catch (NumberFormatException exception) {
            throw new InventoryApiException(HttpStatus.BAD_REQUEST, field + " excede el rango permitido");
        }
    }

    private static int parseNonNegativeInteger(String raw, String field) {
        if (raw == null || !raw.matches("\\d+")) {
            throw new InventoryApiException(HttpStatus.BAD_REQUEST, field + " debe ser un entero no negativo");
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException exception) {
            throw new InventoryApiException(HttpStatus.BAD_REQUEST, field + " excede el rango permitido");
        }
    }

    private static boolean parseStrictBoolean(String raw, String field) {
        if ("true".equals(raw)) return true;
        if ("false".equals(raw)) return false;
        throw new InventoryApiException(HttpStatus.BAD_REQUEST, field + " debe ser true o false");
    }

    private static ItemSlot parseSlot(String raw) {
        if (raw == null) return null;
        try {
            return ItemSlot.valueOf(raw);
        } catch (IllegalArgumentException exception) {
            throw new InventoryApiException(HttpStatus.BAD_REQUEST, "slot no es válido");
        }
    }
}