# Spec: Tower

- Estado: Aprobada por el usuario; implementación en el monolito completada (autorizada el 2026-11-20)
- Fecha: 2026-11-19
- Servicio de origen: `microservices/tower`
- Spec relacionada: `auth.md`; decisiones globales en `PROJECT_DECISIONS.md`

> **Vigencia:** Esta spec conserva el diseño aprobado y la evidencia usada para implementar Tower en el monolito. Las rutas `gateway/` y `microservices/` son referencias históricas al sistema de origen y no están presentes en esta rama.

## Objetivo

El módulo Tower expone consultas de pisos, enemigos asociados y progreso de torre por jugador, preserva datos e IDs e impone ownership y progreso máximo consistente.

## Alcance

Incluye endpoints HTTP de lectura de pisos/enemigos y lectura/actualización del progreso del jugador. Incluye bootstrap inicial desde YAML. No incluye CRUD de catálogo ni cambios de combate/alcance de pisos.

## Evidencia relevada

Fuentes: controladores `gateway/src/tower/controller/{tower.controller.ts,tower-enemy.controller.ts,tower-player-progress.controller.ts}`, DTO/mappers/protos; Java `TowerEntity`, `TowerEnemyEntity`, `TowerPlayerProgressEntity`, servicios JPA/gRPC, `TowerValidator`, runner y repositorios; `microservices/tower/sql/init.sql`, `application.yaml`.

El endpoint actual `GET /tower/:id` interpreta el valor como número de piso y consulta `findByFloor`, aunque el nombre/doc dicen ID. `GET /tower-enemy/:id` interpreta `id` como `tower_id`. Progreso se consulta por playerId con ownership. POST register recibe `{towerId,playerId}`, actualiza la fila del jugador y permite retroceder. `getMaxFloorReached` devuelve la torre asociada, no calcula un máximo. El repositorio espera un único registro por jugador, pero el schema no tiene `UNIQUE(player_id)`. El runner guarda pisos desde YAML en cada inicio con `saveAll`; no hay unicidad en floor y puede duplicarlos.

## Decisiones confirmadas

- TOWER-D-001: La ruta pública identifica el piso por su número; el backend resuelve la PK interna. No exponer `towerId` como entrada del frontend para seleccionar progreso.
- TOWER-D-002: Cargar pisos y relaciones con enemigos desde YAML con IDs explícitos/estables; al iniciar insertar solo lo faltante, sin modificar ni borrar filas existentes.
- TOWER-D-003: El progreso es el máximo piso alcanzado, monotónico. Un request con piso menor deja el progreso actual intacto y devuelve el máximo existente (no downgrade).
- TOWER-D-004: Debe existir una sola fila de progreso por jugador. Se autoriza agregar restricción única después de revisar duplicados; nunca borrar duplicados automáticamente.
- TOWER-D-005: Consultar progreso sin fila devuelve 404.
- TOWER-D-006: Para actualizar progreso el request envía el número de piso. El backend verifica que el jugador exista, valida el piso, resuelve su PK y registra el máximo.
- TOWER-D-007: Un piso sin enemigos responde 404. Una referencia a enemigo inexistente también responde 404, siguiendo la política acordada para World.
- TOWER-D-008: Respuestas usan el sobre global anidado `{data, message:{type,text}}`; `data=null` si no hay payload.

## Requisitos funcionales

- TOWER-001: listar pisos ordenados por número ascendente.
- TOWER-002: consultar piso por número de piso; backend resuelve su PK.
- TOWER-003: listar enemigos por piso.
- TOWER-004: consultar progreso máximo del jugador autenticado y propio.
- TOWER-005: crear/actualizar progreso usando número de piso; validar existencia de jugador y piso.
- TOWER-006: no reducir nunca el máximo piso alcanzado.
- TOWER-007: garantizar una fila de progreso por jugador, también ante concurrencia.
- TOWER-008: cargar catálogo y relaciones desde YAML insert-only, manteniendo IDs existentes.

## Contrato HTTP objetivo

Todas las respuestas exitosas y de error usan `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`.

| Método y ruta objetivo | Entrada | Respuesta/semántica |
|---|---|---|
| `GET /towers` | — | lista de pisos en orden ascendente |
| `GET /towers/floors/{floor}` | floor positivo | detalle del piso; 404 si no existe |
| `GET /towers/floors/{floor}/enemies` | floor positivo | lista de IDs; 404 si el piso no existe, está vacío o tiene referencia rota |
| `GET /players/{playerId}/tower-progress` | — | máximo piso alcanzado; ownership; 404 si aún no tiene progreso |
| `PUT /players/{playerId}/tower-progress` | `{floor}` | valida jugador/piso, resuelve PK y actualiza máximo sin downgrade |

Las rutas requieren JWT. IDs inválidos responden 400; jugador/piso/enemigo inexistente o progreso ausente responde 404; ownership ajeno responde 403.

## Seguridad y validación

- JWT obligatorio en rutas de juego.
- Validar que `playerId` pertenezca al usuario autenticado.
- Validar IDs y número de piso como enteros positivos.
- En actualización, comprobar existencia de Player y Tower; no confiar en `playerId` del path sin ownership.
- Enemigos asociados se validan contra World; referencia ausente falla con 404.

## Persistencia y datos

Conservar tablas `tower.tower`, `tower.tower_enemy` y `tower.tower_player_progress`, filas y referencias. Los YAML separados definen IDs estables para pisos y relaciones/enemigos necesarios. Bootstrap inserta solo IDs faltantes y nunca actualiza ni borra filas existentes.

Agregar unicidad de `tower_player_progress.player_id` después de preflight. `tower.floor` debe ser único para resolver el número de piso a una sola PK; antes de crear/sembrar, validar pisos duplicados y detenerse/reportarlos sin borrarlos. Si hay duplicados preexistentes, no continuar automáticamente.

## Dependencias

- Player: existencia de jugador, ownership e identidad.
- World: validación de enemy IDs asociados a pisos.
- Otros módulos pueden consultar el máximo piso alcanzado para decidir acceso.
- Sustituir llamadas gRPC internas por servicios Java locales.

## Requisitos no funcionales

- TOWER-NFR-001: carga de YAML idempotente y no destructiva.
- TOWER-NFR-002: una única fila de progreso por jugador, consistente ante concurrencia.
- TOWER-NFR-003: progreso máximo monotónico.
- TOWER-NFR-004: conservar referencias lógicas de player/enemy existentes.

## Criterios de aceptación

- Listado y detalle se identifican por floor; el backend traduce al ID interno.
- Progreso ajeno recibe 403; progreso ausente responde 404.
- Registrar un piso actualiza el máximo solo hacia arriba y valida jugador/piso.
- Existe como máximo una fila de progreso por jugador; preflight no borra filas.
- Piso sin enemigos y referencias a enemigos ausentes responden 404.
- Los YAML insertan solo faltantes y reinicios no duplican ni cambian datos existentes.
- Todas las respuestas y errores usan el sobre global.

## Plan original de implementación (completado)

1. Revisar duplicados en progreso y pisos antes de restricciones únicas.
2. Mantener tablas/datos, añadir solo restricciones autorizadas.
3. Implementar YAMLs insert-only con IDs estables.
4. Implementar rutas objetivo por floor y progreso con ownership.
5. Cambiar `getMaxFloorReached` para reflejar máximo monotónico.
6. Validar referencias a World mediante servicios internos.

## Estado de datos fuente

El usuario aprobó previamente la spec de Tower y ahora autorizó su implementación. La lectura de MySQL del 2026-11-20 encontró vacías las tablas `tower`, `tower_enemy` y `tower_player_progress`, sin duplicados por piso o jugador. El YAML fuente contiene pisos 1–3 y rangos, pero no IDs ni relaciones a enemigos. En una base vacía, el runner legado autogenera IDs en el orden de floors; el monolito registrará IDs estables 1, 2 y 3, iguales al número de piso, reproduciendo esa asignación limpia. No se inventan asociaciones de enemigos: el YAML de relaciones queda vacío hasta que haya datos fuente. World también tiene catálogo vacío.

## Gate SDD

- [x] Clave pública, progreso máximo, no-downgrade, ownership y códigos HTTP definidos.
- [x] Seed, IDs estables, cardinalidad y política no destructiva definidos.
- [x] Rutas objetivo y validaciones documentadas.
- [x] Spec aprobada antes de implementar.
