package com.chocolatada.webmmorpg.world.service;
import com.chocolatada.webmmorpg.world.api.WorldViews.EnemyView;
import com.chocolatada.webmmorpg.world.api.WorldViews.MapView;
import java.util.List;
public interface WorldOperations {
 MapView getMapForModule(long mapId);
 EnemyView getEnemyForModule(long enemyId);
 List<EnemyView> getEnemiesForMap(long mapId);
}
