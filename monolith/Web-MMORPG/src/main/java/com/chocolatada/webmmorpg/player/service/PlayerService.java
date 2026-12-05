package com.chocolatada.webmmorpg.player.service;

import com.chocolatada.webmmorpg.player.api.CreatePlayerRequest;
import com.chocolatada.webmmorpg.player.api.PlayerApiException;
import com.chocolatada.webmmorpg.player.api.PlayerViews.PlayerView;
import com.chocolatada.webmmorpg.player.api.PlayerViews.RankingItem;
import com.chocolatada.webmmorpg.player.api.PlayerViews.RankingView;
import com.chocolatada.webmmorpg.player.api.RenamePlayerRequest;
import com.chocolatada.webmmorpg.player.api.StatAllocationRequest;
import com.chocolatada.webmmorpg.player.entity.PlayerEntity;
import com.chocolatada.webmmorpg.player.repository.PlayerRepository;
import com.chocolatada.webmmorpg.playerclass.api.ClassApiException;
import com.chocolatada.webmmorpg.playerclass.service.PlayerClassService;
import java.util.List;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlayerService {
    private static final int MAX_INT = Integer.MAX_VALUE;
    private final PlayerRepository playerRepository;
    private final PlayerClassService classService;
    private final JdbcTemplate jdbc;

    public PlayerService(PlayerRepository playerRepository, PlayerClassService classService, JdbcTemplate jdbc) {
        this.playerRepository = playerRepository;
        this.classService = classService;
        this.jdbc = jdbc;
    }

    @Transactional
    public PlayerView create(long userId, CreatePlayerRequest request) {
        try {
            classService.getClass(request.getClassId());
        } catch (ClassApiException exception) {
            if (exception.getStatus() == HttpStatus.NOT_FOUND) {
                throw new PlayerApiException(HttpStatus.NOT_FOUND, "La clase indicada no existe");
            }
            throw exception;
        }

        lockUserRow(userId);
        if (!playerRepository.findAliveByUserIdForUpdate(userId).isEmpty()) {
            throw new PlayerApiException(HttpStatus.CONFLICT, "El usuario ya tiene un personaje vivo");
        }
        ensureNameAvailable(request.getName(), null);

        try {
            PlayerEntity player = new PlayerEntity(userId, request.getClassId(), request.getName());
            return PlayerView.from(playerRepository.saveAndFlush(player));
        } catch (DataIntegrityViolationException exception) {
            throw new PlayerApiException(HttpStatus.CONFLICT, "El nombre del personaje ya está ocupado");
        }
    }

    @Transactional(readOnly = true)
    public PlayerView getMyAlivePlayer(long userId) {
        PlayerEntity player = playerRepository.findByUserIdAndAliveTrue(userId)
                .orElseThrow(() -> new PlayerApiException(HttpStatus.NOT_FOUND, "No tienes un personaje vivo"));
        return PlayerView.from(player);
    }

    @Transactional(readOnly = true)
    public PlayerView getById(long playerId, long userId) {
        PlayerEntity player = playerRepository.findById(playerId)
                .orElseThrow(() -> new PlayerApiException(HttpStatus.NOT_FOUND, "Personaje no encontrado"));
        ensureOwner(player, userId);
        return PlayerView.from(player);
    }

    @Transactional
    public PlayerView lockForInventoryOperation(long playerId, long userId) {
        PlayerEntity player = playerRepository.findByIdForUpdate(playerId)
                .orElseThrow(() -> new PlayerApiException(HttpStatus.NOT_FOUND, "Personaje no encontrado"));
        ensureOwner(player, userId);
        return PlayerView.from(player);
    }

    /** Locks the Player row while another module performs a write keyed by playerId. */
    @Transactional
    public void lockForTowerProgress(long playerId, long userId) {
        PlayerEntity player = playerRepository.findByIdForUpdate(playerId)
                .orElseThrow(() -> new PlayerApiException(HttpStatus.NOT_FOUND, "Personaje no encontrado"));
        ensureOwner(player, userId);
    }

    @Transactional
    public PlayerView rename(long playerId, long userId, RenamePlayerRequest request) {
        PlayerEntity player = playerRepository.findByIdForUpdate(playerId)
                .orElseThrow(() -> new PlayerApiException(HttpStatus.NOT_FOUND, "Personaje no encontrado"));
        ensureOwner(player, userId);
        ensureNameAvailable(request.getName(), playerId);
        player.setName(request.getName());
        try {
            return PlayerView.from(playerRepository.saveAndFlush(player));
        } catch (DataIntegrityViolationException exception) {
            throw new PlayerApiException(HttpStatus.CONFLICT, "El nombre del personaje ya está ocupado");
        }
    }

    @Transactional
    public PlayerView allocateStats(long playerId, long userId, StatAllocationRequest request) {
        PlayerEntity player = playerRepository.findByIdForUpdate(playerId)
                .orElseThrow(() -> new PlayerApiException(HttpStatus.NOT_FOUND, "Personaje no encontrado"));
        ensureOwner(player, userId);
        if (!player.isAlive()) {
            throw new PlayerApiException(HttpStatus.CONFLICT, "No se pueden asignar puntos a un personaje muerto");
        }

        int hp = valueOrZero(request.getHpBonus());
        int atk = valueOrZero(request.getAtkBonus());
        int def = valueOrZero(request.getDefBonus());
        int stamina = valueOrZero(request.getStaminaBonus());
        int accuracy = valueOrZero(request.getAccuracyBonus());
        int evasion = valueOrZero(request.getEvasionBonus());
        long allocation = (long) hp + atk + def + stamina + accuracy + evasion;
        if (allocation == 0) throw new PlayerApiException(HttpStatus.BAD_REQUEST, "Debe asignarse al menos un punto");
        if (allocation > player.getFreeStatPoints()) {
            throw new PlayerApiException(HttpStatus.CONFLICT, "No hay suficientes puntos libres");
        }

        player.setHpBonus(addWithinInt(player.getHpBonus(), hp));
        player.setAtkBonus(addWithinInt(player.getAtkBonus(), atk));
        player.setDefBonus(addWithinInt(player.getDefBonus(), def));
        player.setStaminaBonus(addWithinInt(player.getStaminaBonus(), stamina));
        player.setAccuracyBonus(addWithinInt(player.getAccuracyBonus(), accuracy));
        player.setEvasionBonus(addWithinInt(player.getEvasionBonus(), evasion));
        player.setFreeStatPoints((int) (player.getFreeStatPoints() - allocation));
        return PlayerView.from(playerRepository.saveAndFlush(player));
    }

    @Transactional(readOnly = true)
    public RankingView ranking(int page, int limit, boolean alive) {
        if (page < 1) throw new PlayerApiException(HttpStatus.BAD_REQUEST, "page debe ser mayor o igual a 1");
        if (limit < 10 || limit > 100) {
            throw new PlayerApiException(HttpStatus.BAD_REQUEST, "limit debe estar entre 10 y 100");
        }
        Sort sort = Sort.by(Sort.Order.desc("level"), Sort.Order.asc("id"));
        Page<PlayerEntity> result = playerRepository.findRanking(alive, PageRequest.of(page - 1, limit, sort));
        List<RankingItem> items = result.getContent().stream().map(RankingItem::from).toList();
        return new RankingView(items, page, limit, result.getTotalElements());
    }

    @Transactional
    public PlayerCombatSnapshot lockForCombat(long playerId) {
        return lockForCombat(playerId, null);
    }

    @Transactional
    public PlayerCombatSnapshot lockForCombat(long playerId, Long userId) {
        if (userId != null) {
            Long ownerId = playerRepository.findUserIdById(playerId)
                    .orElseThrow(() -> new PlayerApiException(HttpStatus.NOT_FOUND, "Personaje no encontrado"));
            if (!ownerId.equals(userId)) {
                throw new PlayerApiException(HttpStatus.FORBIDDEN,
                        "No tienes permiso para acceder a este personaje");
            }
        }
        PlayerEntity player;
        try {
            player = playerRepository.findByIdForUpdateNowait(playerId)
                    .orElseThrow(() -> new PlayerApiException(HttpStatus.NOT_FOUND, "Personaje no encontrado"));
        } catch (PessimisticLockingFailureException exception) {
            throw new PlayerApiException(HttpStatus.CONFLICT, "El personaje ya está participando en un combate");
        }
        if (userId != null) ensureOwner(player, userId);
        if (!player.isAlive()) throw new PlayerApiException(HttpStatus.CONFLICT, "Un personaje muerto no puede combatir");
        return snapshot(player);
    }

    @Transactional(readOnly = true)
    public List<PlayerPublicCombatSummary> getPublicCombatSummaries(Collection<Long> playerIds) {
        List<Long> ids = playerIds.stream().distinct().toList();
        Map<Long, PlayerEntity> players = playerRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(PlayerEntity::getId, Function.identity()));
        return ids.stream().map(id -> {
            PlayerEntity player = players.get(id);
            if (player == null) throw new PlayerApiException(HttpStatus.NOT_FOUND, "Personaje no encontrado");
            return new PlayerPublicCombatSummary(player.getId(), player.getName(), player.getLevel());
        }).toList();
    }

    @Transactional
    public void applyCombatRewards(long playerId, int goldReward, int experienceReward) {
        if (goldReward < 0 || experienceReward < 0) {
            throw new PlayerApiException(HttpStatus.CONFLICT, "La recompensa de combate no es válida");
        }
        PlayerEntity player = playerRepository.findByIdForUpdate(playerId)
                .orElseThrow(() -> new PlayerApiException(HttpStatus.NOT_FOUND, "Personaje no encontrado"));
        player.setGold(addWithinInt(player.getGold(), goldReward));

        if (player.getLevel() == 50) {
            player.setExperience(0);
            player.setExperienceLimit(calculateExperienceLimit(50));
        } else {
            long newExperience = (long) player.getExperience() + experienceReward;
            if (newExperience >= player.getExperienceLimit()) {
                player.setLevel(player.getLevel() + 1);
                player.setExperience(0);
                player.setExperienceLimit(calculateExperienceLimit(player.getLevel()));
                player.setFreeStatPoints(addWithinInt(player.getFreeStatPoints(), 1));
            } else if (newExperience > MAX_INT) {
                throw new PlayerApiException(HttpStatus.CONFLICT, "La experiencia excede el máximo permitido");
            } else {
                player.setExperience((int) newExperience);
            }
        }
        playerRepository.saveAndFlush(player);
    }

    @Transactional
    public void markDead(long playerId) {
        PlayerEntity player = playerRepository.findByIdForUpdate(playerId)
                .orElseThrow(() -> new PlayerApiException(HttpStatus.NOT_FOUND, "Personaje no encontrado"));
        player.setAlive(false);
        playerRepository.saveAndFlush(player);
    }

    private void lockUserRow(long userId) {
        List<Long> rows = jdbc.query("SELECT id FROM auth.users WHERE id = ? FOR UPDATE",
                (resultSet, rowNum) -> resultSet.getLong(1), userId);
        if (rows.isEmpty()) throw new PlayerApiException(HttpStatus.UNAUTHORIZED, "La cuenta autenticada ya no existe");
    }

    private void ensureOwner(PlayerEntity player, long userId) {
        if (!player.getUserId().equals(userId)) {
            throw new PlayerApiException(HttpStatus.FORBIDDEN, "No tienes permiso para acceder a este personaje");
        }
    }

    private void ensureNameAvailable(String name, Long excludedId) {
        if (playerRepository.existsByCaseInsensitiveName(name, excludedId) > 0) {
            throw new PlayerApiException(HttpStatus.CONFLICT, "El nombre del personaje ya está ocupado");
        }
    }

    private static int valueOrZero(Integer value) { return value == null ? 0 : value; }

    private static int addWithinInt(int current, int increment) {
        long result = (long) current + increment;
        if (result < 0 || result > MAX_INT) {
            throw new PlayerApiException(HttpStatus.CONFLICT, "La operación excede el máximo permitido");
        }
        return (int) result;
    }

    private static int calculateExperienceLimit(int level) {
        return (int) (100 * Math.pow(level, 2.5) + 50 * Math.pow(1.08f, level));
    }

    private static PlayerCombatSnapshot snapshot(PlayerEntity p) {
        return new PlayerCombatSnapshot(p.getId(), p.getUserId(), p.getClassId(), p.getName(), p.isAlive(),
                p.getGold(), p.getLevel(), p.getExperience(), p.getExperienceLimit(), p.getFreeStatPoints(),
                p.getHpBonus(), p.getAtkBonus(), p.getDefBonus(), p.getStaminaBonus(),
                p.getAccuracyBonus(), p.getEvasionBonus());
    }
}
