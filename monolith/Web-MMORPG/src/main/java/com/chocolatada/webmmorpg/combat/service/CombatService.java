package com.chocolatada.webmmorpg.combat.service;

import com.chocolatada.webmmorpg.combat.api.CombatApiException;
import com.chocolatada.webmmorpg.combat.api.CombatViews.*;
import com.chocolatada.webmmorpg.combat.entity.CombatHistoryEntity;
import com.chocolatada.webmmorpg.combat.entity.FatalCombatReplayEntity;
import com.chocolatada.webmmorpg.combat.repository.CombatHistoryRepository;
import com.chocolatada.webmmorpg.combat.repository.FatalCombatReplayRepository;
import com.chocolatada.webmmorpg.inventory.api.InventoryApiException;
import com.chocolatada.webmmorpg.inventory.api.InventoryViews.EquipmentBonuses;
import com.chocolatada.webmmorpg.inventory.service.InventoryOperations;
import com.chocolatada.webmmorpg.loot.api.LootApiException;
import com.chocolatada.webmmorpg.loot.service.LootOperations;
import com.chocolatada.webmmorpg.loot.service.LootRollResult;
import com.chocolatada.webmmorpg.player.api.PlayerApiException;
import com.chocolatada.webmmorpg.player.service.PlayerCombatSnapshot;
import com.chocolatada.webmmorpg.player.service.PlayerPublicCombatSummary;
import com.chocolatada.webmmorpg.player.service.PlayerService;
import com.chocolatada.webmmorpg.playerclass.api.ClassApiException;
import com.chocolatada.webmmorpg.playerclass.service.PlayerClassService;
import com.chocolatada.webmmorpg.playerclass.service.ScaledClassStats;
import com.chocolatada.webmmorpg.world.api.WorldApiException;
import com.chocolatada.webmmorpg.world.api.WorldViews.EnemyView;
import com.chocolatada.webmmorpg.world.service.WorldOperations;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class CombatService {
    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 100;
    private static final TypeReference<List<Turn>> TURN_LIST = new TypeReference<>() {};
    private static final TypeReference<Result> RESULT_TYPE = new TypeReference<>() {};

    private final CombatHistoryRepository historyRepository;
    private final FatalCombatReplayRepository replayRepository;
    private final PlayerService playerService;
    private final PlayerClassService classService;
    private final InventoryOperations inventory;
    private final WorldOperations world;
    private final LootOperations loot;
    private final CombatEngine engine;
    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public CombatService(CombatHistoryRepository historyRepository, FatalCombatReplayRepository replayRepository,
                         PlayerService playerService, PlayerClassService classService,
                         InventoryOperations inventory, WorldOperations world, LootOperations loot,
                         CombatEngine engine, JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.historyRepository = historyRepository;
        this.replayRepository = replayRepository;
        this.playerService = playerService;
        this.classService = classService;
        this.inventory = inventory;
        this.world = world;
        this.loot = loot;
        this.engine = engine;
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Result process(long userId, Long playerId, Long enemyId, String rawKey) {
        if (playerId == null || playerId <= 0) throw badRequest("playerId debe ser un entero positivo");
        if (enemyId == null || enemyId <= 0) throw badRequest("enemyId debe ser un entero positivo");
        String idempotencyKey = normalizeUuid(rawKey);
        String lockName = idempotencyLockName(userId, idempotencyKey);
        acquireIdempotencyLock(lockName);
        ExistingRequest prior = findPriorRequest(userId, idempotencyKey);
        String requestHash = requestHash(playerId, enemyId);
        if (prior != null) {
            try {
                playerService.getById(playerId, userId); // Ownership check only; fatal replays may target dead players.
            } catch (PlayerApiException exception) {
                throw fromPlayer(exception);
            }
            if (!requestHash.equals(prior.requestHash())) {
                throw conflict("La Idempotency-Key ya fue utilizada con otro payload");
            }
            if (!"COMPLETED".equals(prior.status()) || prior.responseJson() == null) {
                throw conflict("La Idempotency-Key ya está en uso");
            }
            return deserializeResult(prior.responseJson());
        }

        jdbc.update("INSERT INTO combat.combat_idempotency "
                        + "(user_id, idempotency_key, request_hash, status) VALUES (?, ?, ?, 'IN_PROGRESS')",
                userId, idempotencyKey, requestHash);

        PlayerCombatSnapshot player;
        try {
            player = playerService.lockForCombat(playerId, userId);
        } catch (PlayerApiException exception) {
            throw fromPlayer(exception);
        }
        EnemyView enemy;
        try {
            enemy = world.getEnemyForModule(enemyId);
        } catch (WorldApiException exception) {
            throw new CombatApiException(exception.getStatus(), exception.getMessage());
        }

        EquipmentBonuses equipment;
        try {
            equipment = inventory.getEquipmentBonusesForCombat(playerId);
        } catch (InventoryApiException exception) {
            throw new CombatApiException(exception.getStatus(), exception.getMessage());
        }
        ScaledClassStats playerStats;
        try {
            playerStats = classService.getScaledStats(player.classId(),
                    player.hpBonus(), player.atkBonus(), player.defBonus(), player.staminaBonus(),
                    player.accuracyBonus(), player.evasionBonus(), player.level());
        } catch (ClassApiException exception) {
            throw new CombatApiException(exception.getStatus(), exception.getMessage());
        }

        Combatant playerCombatant = new Combatant(
                finiteFloat(playerStats.critRate() + equipment.critRate(), "critRate"),
                finiteFloat(playerStats.critDamage() + equipment.critDamage(), "critDamage"),
                checkedStat(playerStats.hp(), equipment.hp(), "hp"),
                checkedStat(playerStats.atk(), equipment.atk(), "atk"),
                checkedStat(playerStats.def(), equipment.def(), "def"),
                checkedStat(playerStats.stamina(), equipment.stamina(), "stamina"),
                checkedStat(playerStats.accuracy(), equipment.accuracy(), "accuracy"),
                checkedStat(playerStats.evasion(), equipment.evasion(), "evasion"));
        Combatant enemyCombatant = new Combatant(enemy.critRate(), enemy.critDamage(), enemy.hp(), enemy.atk(),
                enemy.def(), enemy.stamina(), enemy.accuracy(), enemy.evasion());
        List<Turn> turns = engine.simulate(playerCombatant, enemyCombatant);
        boolean wasFatal = playerCombatant.hp() <= 0;
        int effectiveExperienceReward = player.level() >= 50 ? 0 : enemy.experience();

        CombatHistoryEntity history = historyRepository.saveAndFlush(
                new CombatHistoryEntity(playerId, enemyId, turns.size(), wasFatal, LocalDate.now()));
        Loot combatLoot = new Loot(0, 0, null);
        if (wasFatal) {
            try {
                playerService.markDead(playerId);
            } catch (PlayerApiException exception) {
                throw fromPlayer(exception);
            }
            replayRepository.saveAndFlush(new FatalCombatReplayEntity(history, serialize(turns)));
        } else {
            LootRollResult drop;
            try {
                drop = loot.rollEnemyLoot(enemyId);
            } catch (LootApiException exception) {
                throw new CombatApiException(exception.getStatus(), exception.getMessage());
            }
            try {
                playerService.applyCombatRewards(playerId, enemy.gold(), effectiveExperienceReward);
                if (drop.dropped() && drop.itemId() != null) inventory.addLootItem(playerId, drop.itemId());
            } catch (PlayerApiException exception) {
                throw fromPlayer(exception);
            } catch (InventoryApiException exception) {
                throw new CombatApiException(exception.getStatus(), exception.getMessage());
            }
            combatLoot = new Loot(enemy.gold(), effectiveExperienceReward, drop.itemId());
        }

        Result result = new Result(history.getId(), wasFatal, turns.size(), turns, combatLoot);
        jdbc.update("UPDATE combat.combat_idempotency SET status='COMPLETED', response_json=? "
                        + "WHERE user_id=? AND idempotency_key=?",
                serialize(result), userId, idempotencyKey);
        return result;
    }

    @Transactional(readOnly = true)
    public HistoryPage history(long userId, long playerId, int page, int limit) {
        validatePage(page, limit);
        try {
            playerService.getById(playerId, userId);
        } catch (PlayerApiException exception) {
            throw fromPlayer(exception);
        }
        Page<CombatHistoryEntity> result = historyRepository.findByPlayerId(playerId, pageRequest(page, limit));
        List<HistoryItem> items = result.getContent().stream().map(CombatService::historyItem).toList();
        return new HistoryPage(items, page, limit, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public WinCount winCount(long userId, long playerId) {
        try {
            playerService.getById(playerId, userId);
        } catch (PlayerApiException exception) {
            throw fromPlayer(exception);
        }
        return new WinCount(historyRepository.countByPlayerIdAndWasFatalFalse(playerId));
    }

    @Transactional(readOnly = true)
    public RecentCombatsPage recent(int page, int limit) {
        validatePage(page, limit);
        Page<CombatHistoryEntity> result = historyRepository.findAll(pageRequest(page, limit));
        List<CombatHistoryEntity> combats = result.getContent();
        Map<Long, PlayerPublicCombatSummary> summaries = summaries(combats.stream()
                .map(CombatHistoryEntity::getPlayerId).toList());
        List<RecentCombat> items = combats.stream().map(history -> {
            PlayerPublicCombatSummary player = summaries.get(history.getPlayerId());
            return new RecentCombat(history.getId(), player.name(), player.level(), history.getEnemyId(),
                    history.isWasFatal(), history.getDate().toString(), history.getTotalTurns());
        }).toList();
        return new RecentCombatsPage(items, page, limit, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public Replay replay(long combatId) {
        if (combatId <= 0) throw badRequest("combatId debe ser un entero positivo");
        FatalCombatReplayEntity replay = replayRepository.findByCombatHistory_Id(combatId)
                .orElseThrow(() -> new CombatApiException(HttpStatus.NOT_FOUND, "Replay fatal no encontrado"));
        try {
            return new Replay(objectMapper.readValue(replay.getTurnLog(), TURN_LIST));
        } catch (JacksonException exception) {
            throw new CombatApiException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo procesar el replay");
        }
    }

    @Transactional(readOnly = true)
    public RecentFatalitiesPage recentFatalities(int page, int limit) {
        validatePage(page, limit);
        Page<FatalCombatReplayEntity> result = replayRepository.findRecentFatalities(PageRequest.of(page - 1, limit));
        List<FatalCombatReplayEntity> replays = result.getContent();
        List<CombatHistoryEntity> histories = replays.stream().map(FatalCombatReplayEntity::getCombatHistory).toList();
        Map<Long, PlayerPublicCombatSummary> summaries = summaries(histories.stream()
                .map(CombatHistoryEntity::getPlayerId).toList());
        List<RecentFatality> items = histories.stream().map(history -> {
            PlayerPublicCombatSummary player = summaries.get(history.getPlayerId());
            return new RecentFatality(history.getId(), player.name(), player.level(), history.getEnemyId(),
                    history.getDate().toString(), history.getTotalTurns());
        }).toList();
        return new RecentFatalitiesPage(items, page, limit, result.getTotalElements());
    }

    private Map<Long, PlayerPublicCombatSummary> summaries(List<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        try {
            return playerService.getPublicCombatSummaries(ids).stream()
                    .collect(java.util.stream.Collectors.toMap(PlayerPublicCombatSummary::id, value -> value));
        } catch (PlayerApiException exception) {
            throw fromPlayer(exception);
        }
    }

    private ExistingRequest findPriorRequest(long userId, String key) {
        List<ExistingRequest> rows = jdbc.query("SELECT request_hash, status, response_json "
                        + "FROM combat.combat_idempotency WHERE user_id=? AND idempotency_key=?",
                (rs, rowNum) -> new ExistingRequest(rs.getString("request_hash"), rs.getString("status"),
                        rs.getString("response_json")), userId, key);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private void acquireIdempotencyLock(String lockName) {
        Integer acquired;
        try {
            acquired = jdbc.queryForObject("SELECT GET_LOCK(?, 0)", Integer.class, lockName);
        } catch (DataAccessException exception) {
            throw new CombatApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo adquirir el bloqueo de idempotencia");
        }
        if (acquired == null || acquired != 1) throw conflict("La Idempotency-Key ya está en uso");
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                try {
                    jdbc.queryForObject("SELECT RELEASE_LOCK(?)", Integer.class, lockName);
                } catch (DataAccessException ignored) {
                    // MySQL releases the session lock when the connection closes.
                }
            }
        });
    }

    private String idempotencyLockName(long userId, String key) {
        return "combat:id:" + sha256(userId + ":" + key).substring(0, 54);
    }

    private String requestHash(long playerId, long enemyId) {
        return sha256("{\"playerId\":" + playerId + ",\"enemyId\":" + enemyId + "}");
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible", exception);
        }
    }

    private String normalizeUuid(String rawKey) {
        if (rawKey == null || !rawKey.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            throw badRequest("Idempotency-Key debe ser un UUID válido");
        }
        try {
            return UUID.fromString(rawKey).toString();
        } catch (IllegalArgumentException exception) {
            throw badRequest("Idempotency-Key debe ser un UUID válido");
        }
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException exception) {
            throw new IllegalStateException("No se pudo serializar el resultado del combate", exception);
        }
    }

    private Result deserializeResult(String value) {
        try {
            return objectMapper.readValue(value, RESULT_TYPE);
        } catch (JacksonException exception) {
            throw new CombatApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo recuperar el resultado guardado del combate");
        }
    }

    private static int checkedStat(int scaledStat, long equipmentBonus, String field) {
        long total = (long) scaledStat + equipmentBonus;
        if (total < 0 || total > Integer.MAX_VALUE) {
            throw badRequest("El bono de " + field + " excede el rango permitido");
        }
        return (int) total;
    }

    private static float finiteFloat(double value, String field) {
        if (!Double.isFinite(value) || value < -Float.MAX_VALUE || value > Float.MAX_VALUE) {
            throw badRequest("El valor de " + field + " excede el rango permitido");
        }
        return (float) value;
    }

    private static HistoryItem historyItem(CombatHistoryEntity history) {
        return new HistoryItem(history.getEnemyId(), history.isWasFatal(), history.getDate().toString(),
                history.getTotalTurns());
    }

    private static Pageable pageRequest(int page, int limit) {
        return PageRequest.of(page - 1, limit, Sort.by(Sort.Order.desc("date"), Sort.Order.desc("id")));
    }

    private static void validatePage(int page, int limit) {
        if (page < 1) throw badRequest("page debe ser mayor o igual a 1");
        if (limit < 1 || limit > MAX_LIMIT) throw badRequest("limit debe estar entre 1 y 100");
    }

    public static int defaultLimit() { return DEFAULT_LIMIT; }

    private static CombatApiException fromPlayer(PlayerApiException exception) {
        return new CombatApiException(exception.getStatus(), exception.getMessage());
    }
    private static CombatApiException badRequest(String message) {
        return new CombatApiException(HttpStatus.BAD_REQUEST, message);
    }
    private static CombatApiException conflict(String message) {
        return new CombatApiException(HttpStatus.CONFLICT, message);
    }
    private record ExistingRequest(String requestHash, String status, String responseJson) {}
}
