package com.chocolatada.webmmorpg.world.api;
import com.chocolatada.webmmorpg.shared.api.ApiResponse;
import com.chocolatada.webmmorpg.world.api.WorldViews.*;
import com.chocolatada.webmmorpg.world.service.WorldService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController
public class WorldController {
 private final WorldService service;
 public WorldController(WorldService service){this.service=service;}
 @GetMapping("/map") public ApiResponse<Maps> listMaps(){return ApiResponse.success(service.listMaps(),"Mapas obtenidos");}
 @GetMapping("/map/{id}") public ApiResponse<MapDetail> getMap(@PathVariable String id){return ApiResponse.success(service.getMap(parseId(id)),"Mapa obtenido");}
 @GetMapping("/map/enemies/{id}") public ApiResponse<Pool> getEnemyPool(@PathVariable String id){return ApiResponse.success(service.getEnemyPool(parseId(id)),"Enemigos del mapa obtenidos");}
 @GetMapping("/map/enemies-expanded/{id}") public ApiResponse<Enemies> getExpandedEnemies(@PathVariable String id){return ApiResponse.success(service.getExpandedEnemies(parseId(id)),"Enemigos del mapa obtenidos");}
 @GetMapping("/enemy/{id}") public ApiResponse<EnemyDetail> getEnemy(@PathVariable String id){return ApiResponse.success(service.getEnemy(parseId(id)),"Enemigo obtenido");}
 @GetMapping("/npc") public ApiResponse<Npcs> listNpcs(){return ApiResponse.success(service.listNpcs(),"NPCs obtenidos");}
 @GetMapping("/npc/{id}") public ApiResponse<NpcDetail> getNpc(@PathVariable String id){return ApiResponse.success(service.getNpc(parseId(id)),"NPC obtenido");}
 @GetMapping("/npc-item/{npcId}") public ApiResponse<NpcItems> getNpcItems(@PathVariable String npcId){return ApiResponse.success(service.getNpcItems(parseId(npcId)),"Productos del NPC obtenidos");}
 private static long parseId(String raw){if(raw==null||!raw.matches("\\d+"))throw new WorldApiException(HttpStatus.BAD_REQUEST,"ID debe ser entero positivo");try{long id=Long.parseLong(raw);if(id<=0)throw new WorldApiException(HttpStatus.BAD_REQUEST,"ID debe ser positivo");return id;}catch(NumberFormatException e){throw new WorldApiException(HttpStatus.BAD_REQUEST,"ID excede el rango permitido");}}
}
