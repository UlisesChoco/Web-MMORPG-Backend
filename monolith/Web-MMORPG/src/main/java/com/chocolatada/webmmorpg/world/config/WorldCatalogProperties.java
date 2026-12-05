package com.chocolatada.webmmorpg.world.config;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties(prefix="world.catalog")
public class WorldCatalogProperties {
 private List<Map<String,Object>> maps=new ArrayList<>(), enemies=new ArrayList<>(), npcs=new ArrayList<>(), npcItems=new ArrayList<>();
 public List<Map<String,Object>> getMaps(){return maps;} public void setMaps(List<Map<String,Object>> x){maps=x;}
 public List<Map<String,Object>> getEnemies(){return enemies;} public void setEnemies(List<Map<String,Object>> x){enemies=x;}
 public List<Map<String,Object>> getNpcs(){return npcs;} public void setNpcs(List<Map<String,Object>> x){npcs=x;}
 public List<Map<String,Object>> getNpcItems(){return npcItems;} public void setNpcItems(List<Map<String,Object>> x){npcItems=x;}
}
