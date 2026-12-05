package com.chocolatada.webmmorpg.combat.api;

import com.chocolatada.webmmorpg.combat.api.CombatViews.HistoryPage;
import com.chocolatada.webmmorpg.combat.api.CombatViews.RecentCombatsPage;
import com.chocolatada.webmmorpg.combat.api.CombatViews.RecentFatalitiesPage;
import com.chocolatada.webmmorpg.combat.api.CombatViews.Replay;
import com.chocolatada.webmmorpg.combat.api.CombatViews.Result;
import com.chocolatada.webmmorpg.combat.api.CombatViews.WinCount;
import com.chocolatada.webmmorpg.combat.service.CombatService;
import com.chocolatada.webmmorpg.shared.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CombatController {
    private final CombatService service;

    public CombatController(CombatService service) { this.service = service; }

    @PostMapping("/combat/process")
    public ResponseEntity<ApiResponse<Result>> process(
            @RequestAttribute("authenticatedUserId") Long userId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ProcessCombatRequest request) {
        if (request == null) {
            throw new CombatApiException(HttpStatus.BAD_REQUEST, "El cuerpo de la solicitud es obligatorio");
        }
        Result result = service.process(userId, request.getPlayerId(), request.getEnemyId(), idempotencyKey);
        return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.success(result, "Combate procesado"));
    }

    @GetMapping("/combat-history/by-player/{playerId}")
    public ApiResponse<HistoryPage> history(
            @PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String limit) {
        return ApiResponse.success(service.history(userId, parsePositiveId(playerId, "playerId"),
                parsePage(page), parseLimit(limit)), "Historial de combate obtenido");
    }

    @GetMapping("/combat-history/win-count/{playerId}")
    public ApiResponse<WinCount> winCount(@PathVariable String playerId,
            @RequestAttribute("authenticatedUserId") Long userId) {
        return ApiResponse.success(service.winCount(userId, parsePositiveId(playerId, "playerId")),
                "Victorias obtenidas");
    }

    @GetMapping("/combat-history/recent")
    public ApiResponse<RecentCombatsPage> recent(@RequestParam(required = false) String page,
            @RequestParam(required = false) String limit) {
        return ApiResponse.success(service.recent(parsePage(page), parseLimit(limit)),
                "Combates recientes obtenidos");
    }

    @GetMapping("/fatal-combat-replay/{combatId}")
    public ApiResponse<Replay> replay(@PathVariable String combatId) {
        return ApiResponse.success(service.replay(parsePositiveId(combatId, "combatId")), "Replay obtenido");
    }

    @GetMapping("/fatal-combat-replay/recent-fatalities")
    public ApiResponse<RecentFatalitiesPage> recentFatalities(@RequestParam(required = false) String page,
            @RequestParam(required = false) String limit) {
        return ApiResponse.success(service.recentFatalities(parsePage(page), parseLimit(limit)),
                "Fatalidades recientes obtenidas");
    }

    private static int parsePage(String raw) {
        if (raw == null) return 1;
        return parseInteger(raw, "page");
    }

    private static int parseLimit(String raw) {
        if (raw == null) return CombatService.defaultLimit();
        return parseInteger(raw, "limit");
    }

    private static int parseInteger(String raw, String field) {
        if (raw == null || !raw.matches("\\d+")) {
            throw new CombatApiException(HttpStatus.BAD_REQUEST, field + " debe ser un entero positivo");
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException exception) {
            throw new CombatApiException(HttpStatus.BAD_REQUEST, field + " excede el rango permitido");
        }
    }

    private static long parsePositiveId(String raw, String field) {
        if (raw == null || !raw.matches("\\d+")) {
            throw new CombatApiException(HttpStatus.BAD_REQUEST, field + " debe ser un entero positivo");
        }
        try {
            long id = Long.parseLong(raw);
            if (id <= 0) throw new CombatApiException(HttpStatus.BAD_REQUEST, field + " debe ser positivo");
            return id;
        } catch (NumberFormatException exception) {
            throw new CombatApiException(HttpStatus.BAD_REQUEST, field + " excede el rango permitido");
        }
    }
}
