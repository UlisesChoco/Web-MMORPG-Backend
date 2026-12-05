package com.chocolatada.webmmorpg.tower.service;

import com.chocolatada.webmmorpg.player.service.PlayerService;
import com.chocolatada.webmmorpg.tower.api.TowerApiException;
import com.chocolatada.webmmorpg.tower.api.TowerViews;
import com.chocolatada.webmmorpg.tower.api.TowerViews.Enemies;
import com.chocolatada.webmmorpg.tower.api.TowerViews.Floor;
import com.chocolatada.webmmorpg.tower.api.TowerViews.Floors;
import com.chocolatada.webmmorpg.tower.api.TowerViews.Progress;
import com.chocolatada.webmmorpg.tower.entity.TowerEntity;
import com.chocolatada.webmmorpg.tower.entity.TowerPlayerProgressEntity;
import com.chocolatada.webmmorpg.tower.repository.TowerEnemyRepository;
import com.chocolatada.webmmorpg.tower.repository.TowerPlayerProgressRepository;
import com.chocolatada.webmmorpg.tower.repository.TowerRepository;
import com.chocolatada.webmmorpg.world.api.WorldApiException;
import com.chocolatada.webmmorpg.world.service.WorldOperations;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TowerService {
    private final TowerRepository towers;
    private final TowerEnemyRepository towerEnemies;
    private final TowerPlayerProgressRepository progress;
    private final PlayerService players;
    private final WorldOperations world;

    public TowerService(TowerRepository towers, TowerEnemyRepository towerEnemies,
                        TowerPlayerProgressRepository progress, PlayerService players, WorldOperations world) {
        this.towers = towers;
        this.towerEnemies = towerEnemies;
        this.progress = progress;
        this.players = players;
        this.world = world;
    }

    @Transactional(readOnly = true)
    public Floors listFloors() {
        return new Floors(towers.findAllByOrderByFloorAsc().stream().map(TowerViews.FloorView::from).toList());
    }

    @Transactional(readOnly = true)
    public Floor getFloor(int floor) {
        return new Floor(TowerViews.FloorView.from(findFloor(floor)));
    }

    @Transactional(readOnly = true)
    public Enemies getEnemies(int floor) {
        findFloor(floor);
        List<Long> enemyIds = towerEnemies.findByFloor(floor).stream().map(row -> row.getEnemyId()).toList();
        if (enemyIds.isEmpty()) throw notFound("No hay enemigos asociados a este piso");
        for (Long enemyId : enemyIds) {
            try {
                world.getEnemyForModule(enemyId);
            } catch (WorldApiException exception) {
                if (exception.getStatus() == HttpStatus.NOT_FOUND) {
                    throw notFound("El piso referencia un enemigo que no existe");
                }
                throw exception;
            }
        }
        return new Enemies(enemyIds);
    }

    @Transactional(readOnly = true)
    public Progress getProgress(long playerId, long userId) {
        players.getById(playerId, userId);
        TowerPlayerProgressEntity row = progress.findProgressWithTower(playerId)
                .orElseThrow(() -> notFound("El jugador aún no tiene progreso de torre"));
        return new Progress(row.getTower().getFloor());
    }

    @Transactional
    public Progress updateProgress(long playerId, long userId, int floor) {
        players.lockForTowerProgress(playerId, userId);
        TowerEntity requestedFloor = findFloor(floor);
        TowerPlayerProgressEntity current = progress.findByPlayerId(playerId).orElse(null);
        if (current == null) {
            current = progress.saveAndFlush(new TowerPlayerProgressEntity(requestedFloor, playerId));
            return new Progress(current.getTower().getFloor());
        }
        if (requestedFloor.getFloor() > current.getTower().getFloor()) {
            current.setTower(requestedFloor);
            progress.saveAndFlush(current);
        }
        return new Progress(current.getTower().getFloor());
    }

    private TowerEntity findFloor(int floor) {
        return towers.findByFloor(floor).orElseThrow(() -> notFound("Piso de torre no encontrado"));
    }

    private static TowerApiException notFound(String message) {
        return new TowerApiException(HttpStatus.NOT_FOUND, message);
    }
}
