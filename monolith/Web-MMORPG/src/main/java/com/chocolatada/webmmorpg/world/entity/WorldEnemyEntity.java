package com.chocolatada.webmmorpg.world.entity;
import jakarta.persistence.*;
@Entity @Table(name="enemy", catalog="world")
public class WorldEnemyEntity {
 @Id private Long id;
 @Column(nullable=false) private String name; @Column(nullable=false) private String description;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private EnemyType type;
 @Column(nullable=false) private int level; @Column(nullable=false) private int experience; @Column(nullable=false) private int gold;
 @Column(name="crit_rate",nullable=false) private float critRate; @Column(name="crit_damage",nullable=false) private float critDamage;
 @Column(nullable=false) private int hp; @Column(nullable=false) private int atk; @Column(nullable=false) private int def;
 @Column(nullable=false) private int stamina; @Column(nullable=false) private int accuracy; @Column(nullable=false) private int evasion;
 protected WorldEnemyEntity() {}
 public Long getId(){return id;} public String getName(){return name;} public String getDescription(){return description;} public EnemyType getType(){return type;}
 public int getLevel(){return level;} public int getExperience(){return experience;} public int getGold(){return gold;} public float getCritRate(){return critRate;} public float getCritDamage(){return critDamage;}
 public int getHp(){return hp;} public int getAtk(){return atk;} public int getDef(){return def;} public int getStamina(){return stamina;} public int getAccuracy(){return accuracy;} public int getEvasion(){return evasion;}
}
