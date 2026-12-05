# Spec: World

- Estado: Aprobada por el usuario; implementación en el monolito completada. Carga de datos fuente pendiente.
- Fecha: 2026-11-19
- Servicio de origen: `microservices/world`
- Spec relacionada: `auth.md`; decisiones globales en `PROJECT_DECISIONS.md`

> **Vigencia:** Esta spec conserva el diseño aprobado y la evidencia usada para implementar World en el monolito. Las rutas `gateway/` y `microservices/` son referencias históricas al sistema de origen y no están presentes en esta rama.

## Objetivo

El módulo World expone consultas HTTP de mapas, enemigos, NPCs e inventario de NPCs. Carga esos catálogos desde archivos YAML separados al iniciar la aplicación, solo insertando registros que falten y sin modificar ni borrar los ya existentes.

## Alcance

Incluye endpoints GET de consulta, entidades y relaciones de catálogo, bootstrap inicial desde YAML y consultas internas por Combat/Tower/Loot/Inventory. World será estrictamente de solo lectura por HTTP durante esta etapa; endpoints CRUD quedan para el futuro.

## Evidencia relevada

Fuentes: controladores `gateway/src/world/controller/{map.controller.ts,enemy.controller.ts,npc.controller.ts,npc-item.controller.ts}`, mappers/protos de gateway; Java `MapEntity`, `EnemyEntity`, `NPCEntity`, `NPCItemEntity`, enums `EnemyType`/`NPCType`, servicios JPA/gRPC y repositorios; `microservices/world/sql/init.sql`.

**Comportamiento actual observado (no target):** Todos los endpoints requieren cookie JWT por middleware global. IDs de path no usan ParseIntPipe y se pasan como strings a gRPC. `GET /map/enemies/:id` devuelve lista vacía si no hay enemigos; NPC items da NOT_FOUND si no hay productos. El schema no trae seeds en `init.sql` y las referencias a item/enemigo son lógicas, sin FK cross-service.

## Requisitos funcionales

- WORLD-001: consultar mapa por id.
- WORLD-002: listar mapas.
- WORLD-003: consultar enemigos de un mapa en formato compacto o ampliado.
- WORLD-004: consultar enemigo individual.
- WORLD-005: consultar NPC por id y listar NPCs.
- WORLD-006: listar items/precios ofrecidos por NPC.
- WORLD-007: mantener enums y referencias lógicas requeridas por Combat, Tower y Loot.
- WORLD-008: las rutas de catálogo son públicas y no requieren autenticación.
- WORLD-009: validar todos los IDs de path como enteros positivos; responder 400 si el formato no es válido.
- WORLD-010: devolver 404 si un mapa no tiene enemigos, si un NPC no existe o no tiene items, o si una referencia a item/enemigo requerida por una consulta no existe.
- WORLD-011: cargar mapas, enemigos, NPCs y productos de NPC desde YAMLs separados al inicio; insertar solo registros faltantes, nunca sobrescribir ni borrar los existentes.
- WORLD-012: los YAML declaran IDs explícitos y estables para mapas, enemigos y NPCs. El YAML de productos de NPC referencia `npcId` e `itemId`; el ID propio de la fila de producto puede autogenerarse.
- WORLD-013: todas las respuestas, incluidas las de error, usan el sobre anidado global; `data` es `null` cuando el endpoint no tiene payload.

## API HTTP observada

> **Contrato HTTP objetivo global:** Toda respuesta exitosa o de error usa `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`. `data` contiene el payload funcional o `null` si no hay payload. En las tablas de evidencia, las estructuras heredadas representan el payload funcional que irá dentro de `data`.

| Método y ruta | Contenido observado de `data` | Política objetivo |
|---|---|---|
| `GET /map/:id` | `{map:{id,name,description,rangeLevel}}` | 400 para ID inválido; 404 si no existe |
| `GET /map` | `{maps:[{map:{id,name,description,rangeLevel}}]}` | lista; acceso público |
| `GET /map/enemies/:id` | `{pool:[{id,name,description,gold}]}` | 404 si no hay enemigos o el mapa no existe |
| `GET /map/enemies-expanded/:id` | `{enemies:[{id,name,description,type,level,experience,gold,critRate,critDamage,hp,atk,def,stamina,accuracy,evasion}]}` | 404 si no hay enemigos o el mapa no existe |
| `GET /enemy/:id` | `{enemy:{...campos completos}}` | 404 si no existe |
| `GET /npc/:id` | `{npc:{id,name,description,type}}` | 404 si no existe |
| `GET /npc` | `{npcs:[{id,name,description,type}]}` | lista; acceso público |
| `GET /npc-item/:npcId` | `{items:[{id,itemId,price}]}` | 404 si NPC inexistente o sin items; no distinguir ambos casos |

Todas son rutas GET y públicas. Los paths deben validar ID entero positivo con 400 si es inválido. Errores de entidad ausente/referencia rota se devuelven como 404 usando el sobre global.

## Seguridad y validación

- Las rutas públicas de World no requieren JWT; no hay ownership por catálogo.
- Validar todos los IDs de path como enteros positivos y devolver 400 cuando el formato sea inválido.
- Los datos del catálogo son read-only por HTTP; no exponer operaciones de creación, edición o borrado en esta etapa.
- Validar enums y conversión a JSON de manera estable. IDs referenciados inválidos o ausentes deben fallar con 404, no producir respuestas parciales ni errores 500 accidentales.

## Persistencia y datos

Se conserva el schema `world`, tablas `map`, `enemy`, join `enemy_in_map`, `npc`, `npc_item`; relación de mapas/enemigos y NPC/items queda como en SQL actual. No se añaden FK entre schemas de World e Inventory.

Al iniciar el monolito se cargan datos desde YAMLs distintos para mapas, enemigos, NPCs y productos de NPC. El bootstrap inserta datos faltantes y no actualiza ni borra filas existentes. Los YAML declaran IDs para mapas, enemigos y NPCs. Los productos de NPC referencian NPC e Item por sus IDs; su PK de relación puede autogenerarse. En cada arranque se insertan solo registros que faltan por ID, sin modificar ni borrar filas existentes; un YAML parcial completa únicamente las ausencias.

## Dependencias

- Combat consume detalles de Enemy.
- Tower almacena IDs lógicos de Enemy.
- Loot almacena IDs lógicos de Enemy.
- Inventory: valida que los `itemId` de productos NPC existan; World depende de Inventory para devolver 404 ante referencias rotas.
- Usar llamadas Java locales para las dependencias entre módulos.

## Requisitos no funcionales

- WORLD-NFR-001: consultas de catálogo no deben alterar datos.
- WORLD-NFR-002: conservar IDs y valores de catálogo existentes para no invalidar referencias.
- WORLD-NFR-003: tratar referencias lógicas ausentes de forma determinista y documentada.

## Criterios de aceptación

- Cada endpoint devuelve su contenido acordado dentro de `data` y `message` con la envoltura global.
- Consultas de listas normales devuelven colecciones; consultas a mapa sin enemigos y a NPC inexistente/sin items responden 404.
- World es público y read-only por HTTP.
- IDs inválidos responden 400; entidades o referencias requeridas ausentes responden 404.
- Los YAML separados cargan registros faltantes sin sobrescribir ni borrar filas existentes y mantienen IDs referenciados por Tower/Loot/Combat/Inventory.
- Errores usan el mismo sobre JSON global.

## Plan original de implementación (completado)

1. Definir formato YAML, claves estables y política para datos parciales existentes.
2. Mapear entidades/repositorios al datasource compartido sin alterar tablas.
3. Implementar bootstrap insert-only, preservando filas e IDs existentes.
4. Migrar servicios de lectura y convertir consumidores internos a llamadas Java.
5. Implementar endpoints públicos read-only, validaciones 400/404 y sobre HTTP común.
6. Verificar referencias de IDs entre módulos.

## Datos fuente pendientes para el catálogo

El usuario aprobó la spec de World antes de implementar el módulo. La revisión del sistema de origen encontró que no contenía YAMLs ni bootstrap de catálogos; su script SQL solo creaba tablas. La lectura de MySQL el 2026-11-20 confirmó que `world.map`, `world.enemy`, `world.enemy_in_map`, `world.npc` y `world.npc_item` tenían cero filas. Los ejemplos del README no aportaban valores canónicos. Inventory solo tenía items 1 y 2; Loot referenciaba además enemy ID 1 y item IDs 3 y 4.

No inventar mapas, enemigos, NPCs, relaciones ni precios. Las rutas, entidades y servicios pueden implementarse, pero los cuatro YAML deben quedar sin registros hasta que el usuario proporcione catálogos canónicos o indique una fuente externa. No exponer filas de ejemplo como contenido real.

## Gate SDD

- [ ] Procedencia/propiedad de los datos identificada (pendiente de catálogos fuente; no bloquear implementación de API independiente).
- [x] Catálogo de solo lectura o administración definido.
- [x] Semántica de colecciones vacías y validación aprobada.
- [x] Contratos JSON y autenticación aprobados.
- [x] Spec aprobada antes de implementar.
