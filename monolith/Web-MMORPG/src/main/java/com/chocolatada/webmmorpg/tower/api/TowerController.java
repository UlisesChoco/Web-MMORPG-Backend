package com.chocolatada.webmmorpg.tower.api;

import com.chocolatada.webmmorpg.shared.api.ApiResponse;
import com.chocolatada.webmmorpg.tower.api.TowerViews.Enemies;
import com.chocolatada.webmmorpg.tower.api.TowerViews.Floor;
import com.chocolatada.webmmorpg.tower.api.TowerViews.Floors;
import com.chocolatada.webmmorpg.tower.api.TowerViews.Progress;
import com.chocolatada.webmmorpg.tower.service.TowerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TowerController {
    private final TowerService towerService;

    public TowerController(TowerService towerService) {
        this.towerService = towerService;
    }

    @GetMapping("/towers")
    public ApiResponse<Floors> listFloors() {
        return ApiResponse.success(towerService.listFloors(), "Pisos de torre obtenidos");
    }

    @GetMapping("/towers/floors/{floor}")
    public ApiResponse<Floor> getFloor(@PathVariable String floor) {
        return ApiResponse.success(towerService.getFloor(parseFloor(floor)), "Piso de torre obtenido");
    }

    @GetMapping("/towers/floors/{floor}/enemies")
    public ApiResponse<Enemies> getEnemies(@PathVariable String floor) {
        return ApiResponse.success(towerService.getEnemies(parseFloor(floor)), "Enemigos del piso obtenidos");
    }

    @GetMapping("/players/{playerId}/tower-progress")
    public ApiResponse<Progress> getProgress(
            @PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId) {
        return ApiResponse.success(towerService.getProgress(parsePositiveLong(playerId, "playerId"), userId),
                "Progreso de torre obtenido");
    }

    @PutMapping("/players/{playerId}/tower-progress")
    public ResponseEntity<ApiResponse<Progress>> updateProgress(
            @PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId,
            @Valid @RequestBody UpdateTowerProgressRequest request) {
        Progress progress = towerService.updateProgress(parsePositiveLong(playerId, "playerId"), userId,
                request.floor());
        return ResponseEntity.status(HttpStatus.OK)
                .body(ApiResponse.success(progress, "Progreso de torre actualizado"));
    }

    private static int parseFloor(String raw) {
        if (raw == null || !raw.matches("\\d+")) {
            throw new TowerApiException(HttpStatus.BAD_REQUEST, "floor debe ser un entero positivo");
        }
        try {
            int floor = Integer.parseInt(raw);
            if (floor <= 0) throw new TowerApiException(HttpStatus.BAD_REQUEST, "floor debe ser positivo");
            return floor;
        } catch (NumberFormatException exception) {
            throw new TowerApiException(HttpStatus.BAD_REQUEST, "floor excede el rango permitido");
        }
    }

    private static long parsePositiveLong(String raw, String field) {
        if (raw == null || !raw.matches("\\d+")) {
            throw new TowerApiException(HttpStatus.BAD_REQUEST, field + " debe ser un entero positivo");
        }
        try {
            long value = Long.parseLong(raw);
            if (value <= 0) throw new TowerApiException(HttpStatus.BAD_REQUEST, field + " debe ser positivo");
            return value;
        } catch (NumberFormatException exception) {
            throw new TowerApiException(HttpStatus.BAD_REQUEST, field + " excede el rango permitido");
        }
    }
}
