package com.chocolatada.webmmorpg.player.api;

import com.chocolatada.webmmorpg.player.api.PlayerViews.PlayerView;
import com.chocolatada.webmmorpg.player.api.PlayerViews.RankingView;
import com.chocolatada.webmmorpg.player.service.PlayerService;
import com.chocolatada.webmmorpg.shared.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PlayerController {
    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) { this.playerService = playerService; }

    @PostMapping("/players")
    public ResponseEntity<ApiResponse<Map<String, PlayerView>>> create(
            @RequestAttribute("authenticatedUserId") Long userId,
            @Valid @RequestBody CreatePlayerRequest request) {
        PlayerView player = playerService.create(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(Map.of("player", player), "Personaje creado"));
    }

    @GetMapping("/players/me")
    public ApiResponse<Map<String, PlayerView>> getMyAlivePlayer(
            @RequestAttribute("authenticatedUserId") Long userId) {
        return ApiResponse.success(Map.of("player", playerService.getMyAlivePlayer(userId)), "Personaje obtenido");
    }

    @GetMapping("/players/ranking")
    public ApiResponse<RankingView> ranking(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String limit,
            @RequestParam(required = false) String alive) {
        int parsedPage = page == null ? 1 : parseInteger(page, "page");
        int parsedLimit = limit == null ? 50 : parseInteger(limit, "limit");
        boolean parsedAlive = alive == null || parseBoolean(alive, "alive");
        return ApiResponse.success(playerService.ranking(parsedPage, parsedLimit, parsedAlive), "Ranking obtenido");
    }

    @GetMapping("/players/{playerId}")
    public ApiResponse<Map<String, PlayerView>> getById(
            @PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId) {
        return ApiResponse.success(Map.of("player", playerService.getById(parsePositiveId(playerId), userId)),
                "Personaje obtenido");
    }

    @PatchMapping("/players/{playerId}")
    public ApiResponse<Map<String, PlayerView>> rename(
            @PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId,
            @Valid @RequestBody RenamePlayerRequest request) {
        return ApiResponse.success(Map.of("player", playerService.rename(parsePositiveId(playerId), userId, request)),
                "Nombre actualizado");
    }

    @PostMapping("/players/{playerId}/stat-allocations")
    public ApiResponse<Map<String, PlayerView>> allocateStats(
            @PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId,
            @Valid @RequestBody StatAllocationRequest request) {
        return ApiResponse.success(Map.of("player", playerService.allocateStats(
                parsePositiveId(playerId), userId, request)), "Puntos de estadística asignados");
    }

    private static long parsePositiveId(String raw) {
        if (raw == null || raw.isEmpty() || !raw.matches("\\d+")) {
            throw new PlayerApiException(HttpStatus.BAD_REQUEST, "playerId debe ser un entero positivo");
        }
        long id;
        try {
            id = Long.parseLong(raw);
        } catch (NumberFormatException exception) {
            throw new PlayerApiException(HttpStatus.BAD_REQUEST, "playerId excede el rango permitido");
        }
        if (id <= 0) throw new PlayerApiException(HttpStatus.BAD_REQUEST, "playerId debe ser positivo");
        return id;
    }

    private static int parseInteger(String raw, String field) {
        if (raw == null || raw.isEmpty() || !raw.matches("\\d+")) {
            throw new PlayerApiException(HttpStatus.BAD_REQUEST, field + " debe ser un entero positivo");
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException exception) {
            throw new PlayerApiException(HttpStatus.BAD_REQUEST, field + " excede el rango permitido");
        }
    }

    private static boolean parseBoolean(String raw, String field) {
        if ("true".equals(raw)) return true;
        if ("false".equals(raw)) return false;
        throw new PlayerApiException(HttpStatus.BAD_REQUEST, field + " debe ser true o false");
    }
}
