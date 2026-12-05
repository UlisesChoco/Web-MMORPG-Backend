package com.chocolatada.webmmorpg.world.api;
import com.chocolatada.webmmorpg.world.entity.*;
import java.util.List;
public final class WorldViews {
 private WorldViews(){}
 public record MapView(Long id,String name,String description,String rangeLevel){public static MapView from(WorldMapEntity x){return new MapView(x.getId(),x.getName(),x.getDescription(),x.getRangeLevel());}}
 public record EnemyView(Long id,String name,String description,String type,int level,int experience,int gold,float critRate,float critDamage,int hp,int atk,int def,int stamina,int accuracy,int evasion){public static EnemyView from(WorldEnemyEntity x){return new EnemyView(x.getId(),x.getName(),x.getDescription(),x.getType().name(),x.getLevel(),x.getExperience(),x.getGold(),x.getCritRate(),x.getCritDamage(),x.getHp(),x.getAtk(),x.getDef(),x.getStamina(),x.getAccuracy(),x.getEvasion());}}
 public record PoolEnemy(Long id,String name,String description,int gold){public static PoolEnemy from(WorldEnemyEntity x){return new PoolEnemy(x.getId(),x.getName(),x.getDescription(),x.getGold());}}
 public record NpcView(Long id,String name,String description,String type){public static NpcView from(WorldNpcEntity x){return new NpcView(x.getId(),x.getName(),x.getDescription(),x.getType().name());}}
 public record NpcItemView(Long id,Long itemId,int price){public static NpcItemView from(WorldNpcItemEntity x){return new NpcItemView(x.getId(),x.getItemId(),x.getPrice());}}
 public record MapDetail(MapView map){} public record Maps(List<MapDetail> maps){} public record Pool(List<PoolEnemy> pool){}
 public record Enemies(List<EnemyView> enemies){} public record EnemyDetail(EnemyView enemy){} public record NpcDetail(NpcView npc){}
 public record Npcs(List<NpcView> npcs){} public record NpcItems(List<NpcItemView> items){}
}
