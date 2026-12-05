package com.chocolatada.webmmorpg.playerclass.api;

import com.chocolatada.webmmorpg.playerclass.api.ClassViews.ClassView;
import com.chocolatada.webmmorpg.playerclass.api.ClassViews.ModifierView;
import com.chocolatada.webmmorpg.playerclass.api.ClassViews.ScaledStatsView;
import com.chocolatada.webmmorpg.playerclass.service.PlayerClassService;
import com.chocolatada.webmmorpg.playerclass.service.ScaledClassStats;
import com.chocolatada.webmmorpg.shared.api.ApiResponse;
import java.util.List;
import java.util.Map;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping
public class PlayerClassController {
    private final PlayerClassService service;

    public PlayerClassController(PlayerClassService service) {
        this.service = service;
    }

    @GetMapping("/player-class")
    public ApiResponse<Map<String, List<ClassView>>> listClasses() {
        return ApiResponse.success(Map.of("classes", service.listClasses()), "Clases obtenidas");
    }

    @GetMapping("/player-class/scaled-stats/{id}")
    public ApiResponse<Map<String, ScaledStatsView>> scaledStats(
            @PathVariable String id, @RequestParam MultiValueMap<String, String> query) {
        long classId = positiveId(id, "id");
        int hp = optionalInteger(query, "hp", 0, 0, Integer.MAX_VALUE);
        int atk = optionalInteger(query, "atk", 0, 0, Integer.MAX_VALUE);
        int def = optionalInteger(query, "def", 0, 0, Integer.MAX_VALUE);
        int stamina = optionalInteger(query, "stamina", 0, 0, Integer.MAX_VALUE);
        int accuracy = optionalInteger(query, "accuracy", 0, 0, Integer.MAX_VALUE);
        int evasion = optionalInteger(query, "evasion", 0, 0, Integer.MAX_VALUE);
        int level = optionalInteger(query, "level", 1, 1, 50);
        ScaledClassStats stats = service.getScaledStats(classId, hp, atk, def, stamina, accuracy, evasion, level);
        return ApiResponse.success(Map.of("scaledStats", new ScaledStatsView(stats.hp(), stats.atk(), stats.def(),
                stats.stamina(), stats.accuracy(), stats.evasion(), stats.critRate(), stats.critDamage())),
                "Estadísticas calculadas");
    }

    @GetMapping("/player-class/{id}")
    public ApiResponse<ClassView> getClass(@PathVariable String id) {
        return ApiResponse.success(service.getClass(positiveId(id, "id")), "Clase obtenida");
    }

    @GetMapping("/player-class-modifiers/{id}")
    public ApiResponse<Map<String, ModifierView>> getModifiers(@PathVariable String id) {
        return ApiResponse.success(Map.of("modifiers", service.getModifiers(positiveId(id, "id"))),
                "Modificadores obtenidos");
    }

    private static long positiveId(String raw, String field) {
        long value = parseInteger(raw, field);
        if (value <= 0) throw badRequest(field + " debe ser un entero positivo");
        return value;
    }

    private static int optionalInteger(MultiValueMap<String, String> query, String field,
                                       int defaultValue, int min, int max) {
        String raw = query.getFirst(field);
        if (raw == null) return defaultValue;
        long value = parseInteger(raw, field);
        if (value < min || value > max) {
            throw badRequest(field + " debe estar entre " + min + " y " + max);
        }
        return (int) value;
    }

    private static long parseInteger(String raw, String field) {
        if (raw == null || raw.isEmpty() || !raw.matches("-?\\d+")) {
            throw badRequest(field + " debe ser un entero");
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException exception) {
            throw badRequest(field + " está fuera de rango");
        }
    }

    private static ClassApiException badRequest(String message) {
        return new ClassApiException(org.springframework.http.HttpStatus.BAD_REQUEST, message);
    }
}
