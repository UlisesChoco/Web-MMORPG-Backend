package com.chocolatada.webmmorpg.world.service;
import com.chocolatada.webmmorpg.inventory.service.InventoryOperations;
import com.chocolatada.webmmorpg.world.api.WorldApiException;
import com.chocolatada.webmmorpg.world.api.WorldViews.*;
import com.chocolatada.webmmorpg.world.entity.*;
import com.chocolatada.webmmorpg.world.repository.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Transactional(readOnly=true)
public class WorldService implements WorldOperations {
 private final WorldMapRepository maps; private final WorldEnemyRepository enemies; private final WorldNpcRepository npcs;
 private final WorldEnemyInMapRepository enemyMaps; private final WorldNpcItemRepository npcItems; private final InventoryOperations inventory;
 public WorldService(WorldMapRepository maps,WorldEnemyRepository enemies,WorldNpcRepository npcs,WorldEnemyInMapRepository enemyMaps,WorldNpcItemRepository npcItems,InventoryOperations inventory){this.maps=maps;this.enemies=enemies;this.npcs=npcs;this.enemyMaps=enemyMaps;this.npcItems=npcItems;this.inventory=inventory;}
 public MapDetail getMap(long id){return new MapDetail(MapView.from(findMap(id)));}
 public Maps listMaps(){return new Maps(maps.findAll(org.springframework.data.domain.Sort.by("id")).stream().map(MapView::from).map(MapDetail::new).toList());}
 public Pool getEnemyPool(long mapId){ensureMap(mapId);List<WorldEnemyEntity> rows=enemyMaps.findEnemies(mapId);if(rows.isEmpty())throw notFound("No hay enemigos para el mapa");return new Pool(rows.stream().map(PoolEnemy::from).toList());}
 public Enemies getExpandedEnemies(long mapId){ensureMap(mapId);List<WorldEnemyEntity> rows=enemyMaps.findEnemies(mapId);if(rows.isEmpty())throw notFound("No hay enemigos para el mapa");return new Enemies(rows.stream().map(EnemyView::from).toList());}
 public EnemyDetail getEnemy(long id){return new EnemyDetail(EnemyView.from(findEnemy(id)));}
 public NpcDetail getNpc(long id){return new NpcDetail(NpcView.from(findNpc(id)));}
 public Npcs listNpcs(){return new Npcs(npcs.findAll(org.springframework.data.domain.Sort.by("id")).stream().map(NpcView::from).toList());}
 public NpcItems getNpcItems(long npcId){String missing="NPC no encontrado o sin productos";if(!npcs.existsById(npcId))throw notFound(missing);List<WorldNpcItemEntity> rows=npcItems.findByNpcId(npcId);if(rows.isEmpty())throw notFound(missing);for(WorldNpcItemEntity row:rows)if(!inventory.itemExists(row.getItemId()))throw notFound("El catálogo de items referenciado por el NPC no existe");return new NpcItems(rows.stream().map(NpcItemView::from).toList());}
 @Override public MapView getMapForModule(long id){return MapView.from(findMap(id));}
 @Override public EnemyView getEnemyForModule(long id){return EnemyView.from(findEnemy(id));}
 @Override public List<EnemyView> getEnemiesForMap(long id){ensureMap(id);List<WorldEnemyEntity> rows=enemyMaps.findEnemies(id);if(rows.isEmpty())throw notFound("No hay enemigos para el mapa");return rows.stream().map(EnemyView::from).toList();}
 private void ensureMap(long id){findMap(id);}
 private WorldMapEntity findMap(long id){return maps.findById(id).orElseThrow(()->notFound("Mapa no encontrado"));}
 private WorldEnemyEntity findEnemy(long id){return enemies.findById(id).orElseThrow(()->notFound("Enemigo no encontrado"));}
 private WorldNpcEntity findNpc(long id){return npcs.findById(id).orElseThrow(()->notFound("NPC no encontrado"));}
 private static WorldApiException notFound(String m){return new WorldApiException(HttpStatus.NOT_FOUND,m);}
}
