package com.chocolatada.webmmorpg.loot.api;

import com.chocolatada.webmmorpg.shared.api.ApiResponse;
import com.chocolatada.webmmorpg.loot.api.LootViews.DropTable;
import com.chocolatada.webmmorpg.loot.service.LootService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LootController {
    private final LootService lootService;

    public LootController(LootService lootService) {
        this.lootService = lootService;
    }

    @GetMapping("/loot/drop-table/{enemyId}")
    public ApiResponse<DropTable> getDropTable(@PathVariable String enemyId) {
        return ApiResponse.success(lootService.getEnemyDropTable(parsePositiveId(enemyId)),
                "Tabla de drops obtenida");
    }

    private static long parsePositiveId(String raw) {
        if (raw == null || !raw.matches("\\d+")) {
            throw new LootApiException(HttpStatus.BAD_REQUEST, "enemyId debe ser un entero positivo");
        }
        try {
            long id = Long.parseLong(raw);
            if (id <= 0) throw new LootApiException(HttpStatus.BAD_REQUEST, "enemyId debe ser positivo");
            return id;
        } catch (NumberFormatException exception) {
            throw new LootApiException(HttpStatus.BAD_REQUEST, "enemyId excede el rango permitido");
        }
    }
}
