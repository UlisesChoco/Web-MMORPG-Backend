package com.chocolatada.webmmorpg.world.entity;
import jakarta.persistence.*;
@Entity @Table(name="enemy_in_map", catalog="world")
public class WorldEnemyInMapEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="enemy_id",nullable=false) private WorldEnemyEntity enemy;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="map_id",nullable=false) private WorldMapEntity map;
 protected WorldEnemyInMapEntity() {}
 public Long getId(){return id;} public WorldEnemyEntity getEnemy(){return enemy;} public WorldMapEntity getMap(){return map;}
}
