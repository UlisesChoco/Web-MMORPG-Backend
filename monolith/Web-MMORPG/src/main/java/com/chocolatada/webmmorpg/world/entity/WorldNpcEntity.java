package com.chocolatada.webmmorpg.world.entity;
import jakarta.persistence.*;
@Entity @Table(name="npc", catalog="world")
public class WorldNpcEntity {
 @Id private Long id; @Column(nullable=false) private String name; @Column(nullable=false) private String description;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private NpcType type;
 protected WorldNpcEntity() {}
 public Long getId(){return id;} public String getName(){return name;} public String getDescription(){return description;} public NpcType getType(){return type;}
}
