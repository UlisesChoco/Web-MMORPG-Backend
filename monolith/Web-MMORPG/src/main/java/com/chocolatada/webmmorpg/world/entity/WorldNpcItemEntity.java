package com.chocolatada.webmmorpg.world.entity;
import jakarta.persistence.*;
@Entity @Table(name="npc_item", catalog="world")
public class WorldNpcItemEntity {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="npc_id",nullable=false) private WorldNpcEntity npc;
 @Column(name="item_id",nullable=false) private Long itemId; @Column(nullable=false) private int price;
 protected WorldNpcItemEntity() {}
 public Long getId(){return id;} public WorldNpcEntity getNpc(){return npc;} public Long getItemId(){return itemId;} public int getPrice(){return price;}
}
