package com.chocolatada.webmmorpg.world.service;
import com.chocolatada.webmmorpg.world.config.WorldCatalogProperties;
import java.util.Map;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
@Component
@Order(30)
public class WorldCatalogInitializer implements ApplicationRunner {
 private final JdbcTemplate jdbc; private final WorldCatalogProperties data;
 public WorldCatalogInitializer(JdbcTemplate jdbc,WorldCatalogProperties data){this.jdbc=jdbc;this.data=data;}
 @Override public void run(ApplicationArguments args){
  data.getMaps().forEach(x->insert("world.map",id(x),"INSERT INTO world.map (id,name,description,range_level) VALUES (?,?,?,?)",id(x),str(x,"name"),str(x,"description"),str(x,"rangeLevel")));
  data.getEnemies().forEach(x->insert("world.enemy",id(x),"INSERT INTO world.enemy (id,name,description,type,level,experience,gold,crit_rate,crit_damage,hp,atk,def,stamina,accuracy,evasion) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",id(x),str(x,"name"),str(x,"description"),str(x,"type"),num(x,"level"),num(x,"experience"),num(x,"gold"),dec(x,"critRate"),dec(x,"critDamage"),num(x,"hp"),num(x,"atk"),num(x,"def"),num(x,"stamina"),num(x,"accuracy"),num(x,"evasion")));
  data.getNpcs().forEach(x->insert("world.npc",id(x),"INSERT INTO world.npc (id,name,description,type) VALUES (?,?,?,?)",id(x),str(x,"name"),str(x,"description"),str(x,"type")));
  for(Map<String,Object> x:data.getNpcItems()){
   long npcId=longValue(x,"npcId"),itemId=longValue(x,"itemId");
   if(jdbc.queryForObject("SELECT COUNT(*) FROM world.npc WHERE id=?",Integer.class,npcId)==0)throw new IllegalStateException("World catalog references missing NPC id="+npcId);
   Integer n=jdbc.queryForObject("SELECT COUNT(*) FROM world.npc_item WHERE npc_id=? AND item_id=?",Integer.class,npcId,itemId);
   if(n==null||n==0)jdbc.update("INSERT INTO world.npc_item (npc_id,item_id,price) VALUES (?,?,?)",npcId,itemId,num(x,"price"));
  }
  for(Map<String,Object> map:data.getMaps()){
   Object raw=map.get("enemyIds"); if(raw==null)continue;
   if(!(raw instanceof List<?> ids))throw new IllegalStateException("World map enemyIds must be a YAML list");
   long mapId=id(map);
   for(Object value:ids){
    if(!(value instanceof Number number))throw new IllegalStateException("World map enemyIds must contain integers");
    long enemyId=number.longValue();
    if(jdbc.queryForObject("SELECT COUNT(*) FROM world.enemy WHERE id=?",Integer.class,enemyId)==0)
     throw new IllegalStateException("World map references missing enemy id="+enemyId);
    Integer n=jdbc.queryForObject("SELECT COUNT(*) FROM world.enemy_in_map WHERE map_id=? AND enemy_id=?",Integer.class,mapId,enemyId);
    if(n==null||n==0)jdbc.update("INSERT INTO world.enemy_in_map (enemy_id,map_id) VALUES (?,?)",enemyId,mapId);
   }
  }
 }
 private void insert(String table,long id,String sql,Object... args){Integer n=jdbc.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE id=?",Integer.class,id);if(n==null||n==0)jdbc.update(sql,args);}
 private static long id(Map<String,Object>x){return longValue(x,"id");} private static long longValue(Map<String,Object>x,String k){Object v=x.get(k);if(v instanceof Number n)return n.longValue();throw new IllegalStateException("Invalid World catalog "+k);}
 private static int num(Map<String,Object>x,String k){return Math.toIntExact(longValue(x,k));} private static float dec(Map<String,Object>x,String k){Object v=x.get(k);if(v instanceof Number n)return n.floatValue();throw new IllegalStateException("Invalid World catalog "+k);}
 private static String str(Map<String,Object>x,String k){Object v=x.get(k);if(v instanceof String s)return s;throw new IllegalStateException("Invalid World catalog "+k);}
}
