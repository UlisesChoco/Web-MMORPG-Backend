package com.chocolatada.webmmorpg.world.entity;
import jakarta.persistence.*;
@Entity @Table(name="map", catalog="world")
public class WorldMapEntity {
 @Id private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false) private String description;
 @Column(name="range_level", nullable=false) private String rangeLevel;
 protected WorldMapEntity() {}
 public Long getId(){return id;} public String getName(){return name;} public String getDescription(){return description;} public String getRangeLevel(){return rangeLevel;}
}
