# Spec: Player

- Estado: Aprobada por el usuario; implementación en el monolito completada
- Fecha: 2026-11-19
- Servicio de origen: `microservices/player`
- Spec relacionada: `auth.md`; decisiones globales en `PROJECT_DECISIONS.md`

> **Vigencia:** Esta spec conserva el diseño aprobado y la evidencia usada para implementar Player en el monolito. Las rutas `gateway/` y `microservices/` son referencias históricas al sistema de origen y no están presentes en esta rama.

## Objetivo

Gestionar creación, consulta, ranking y asignación de estadísticas de personajes. Un usuario puede conservar varios personajes muertos, pero nunca tener más de uno vivo. Las muertes son permanentes; solo después de una muerte confirmada puede crear otro personaje.

## Alcance

Incluye crear personaje, consultar propio/por ID, ranking, cambiar nombre, asignar puntos y operaciones internas de Combat para progreso/recompensas/muerte. No incluye borrar personajes. Se preservan tablas/datos salvo restricciones mínimas autorizadas; no se migran filas.

## Evidencia relevada

Fuentes: `gateway/src/player/controller/player.controller.ts`, DTOs, mapper/OwnershipGuard, proto `player.proto`; Java `PlayerServiceGrpcImpl`, `PlayerServiceImpl`, `PlayerLevelServiceImpl`, `PlayerValidator`, `PlayerMapper`, `PlayerEntity`, repositorio; `microservices/player/sql/init.sql`.

No se encontró endpoint de creación ni de asignación de puntos. El mapper suma a valores actuales `gold`, `experience`, `freeStatPoints` y bonos; reemplaza `name`, `level` y `experienceLimit`. Si experiencia supera el límite, sube exactamente un nivel, pone experiencia en cero, recalcula el límite y suma un punto libre. El límite actual es `int(100*level^2.5 + 50*1.08^level)`. `MarkPlayerAsDead` existe internamente, no como endpoint HTTP. El esquema no tiene FK a Auth/Class ni unicidad de `user_id` o `name`.

## Decisiones confirmadas

- PLAYER-D-001: Crear con body `{classId,name}`. `userId` se toma de la sesión y `alive=true` lo establece el backend.
- PLAYER-D-002: Inicialización backend: `level=1`, `gold=0`, `experience=0`, `experienceLimit=154`, `freeStatPoints=0`, todos los bonos 0.
- PLAYER-D-003: Nivel máximo 50; oro, experiencia, límite de experiencia, puntos y bonos no negativos y <= 2,147,483,647.
- PLAYER-D-004: Un usuario puede tener varios personajes históricos, pero como máximo uno vivo. Puede crear otro después de confirmar la muerte del actual.
- PLAYER-D-005: No se permite borrar personajes; la muerte se guarda permanentemente.
- PLAYER-D-006: Nombre globalmente único, case-insensitive y no reutilizable mientras siga asignado a un personaje vivo o muerto. Mantener regla actual de 1–12 caracteres `[A-Za-z0-9_]`.
- PLAYER-D-007: Updates internos suman `gold`, `experience`, `freeStatPoints` y bonos; reemplazan `name`, `level` y `experienceLimit`. Una actualización de experiencia provoca como máximo una subida y resetea experiencia a cero.
- PLAYER-D-008: El cliente no puede modificar `userId`, `alive`, `classId`, oro, experiencia, nivel, `experienceLimit` ni `freeStatPoints` directamente.
- PLAYER-D-009: El usuario puede cambiar el nombre con HTTP y asignar puntos mediante una operación específica; los incrementos de bonos solo se permiten con puntos disponibles.
- PLAYER-D-010: Cada incremento `+1` de un bono consume exactamente un `freeStatPoint`; asignaciones múltiples son atómicas.
- PLAYER-D-011: Al llegar a nivel 50, no se otorga más experiencia ni puntos por nivel; se mantienen `level=50`, `experience=0` y el límite calculado para nivel 50. Combat puede seguir otorgando oro.
- PLAYER-D-012: Ranking requiere JWT, es visible a cualquier usuario autenticado y solo expone datos del personaje, nunca email/userId/datos de cuenta.
- PLAYER-D-013: Ranking usa `page` desde 1, `limit` default 50 (rango 10–100), orden `level DESC, id ASC`; `alive` acepta solo `true|false`, default true. Respuesta `{items,page,limit,total}`.
- PLAYER-D-014: La ruta propia pasa a `GET /players/me` para evitar colisión.
- PLAYER-D-015: Crear serializa por cuenta autenticada dentro de transacción, verifica que no haya personaje vivo y rechaza con 409 si existe. Si coincide con una muerte en curso, procede solo después de que la muerte haya hecho commit.
- PLAYER-D-016: Antes de aplicar unicidad, revisar nombres duplicados y usuarios con múltiples personajes vivos. Ante datos incompatibles, detener y reportar; no borrar filas automáticamente.
- PLAYER-D-017: Combat es transaccional y exclusivo por personaje; se detalla en `combat.md`.
- PLAYER-D-018: Player, Class y Auth conservan sus catálogos `player`, `class` y `auth` separados en la misma instancia MySQL y usan la conexión JDBC del monolito. Las entidades deben indicar explícitamente el catálogo; `classId` se valida a través del servicio interno Class.
- PLAYER-D-019: Para crear, primero bloquear la fila `auth.users` del usuario y luego hacer una lectura bloqueante `SELECT ... FOR UPDATE` de sus personajes vivos. Si un combate está procesando la muerte del personaje, la creación espera el commit y vuelve a evaluar `alive`; entonces permite crear si quedó muerto, o devuelve 409 si sigue vivo. Combat bloquea el mismo registro de Player de forma no bloqueante y devuelve 409 si ya está ocupado; no debe adquirir después un lock de Auth.
- PLAYER-D-020: La unicidad global case-insensitive de nombres se aplica con un índice único sobre `LOWER(name)` en MySQL. Antes de agregarlo, el preflight detecta duplicados con `LOWER(name)` y múltiples personajes vivos por usuario. Si encuentra datos incompatibles, aborta el arranque con diagnóstico y no modifica ni borra filas.
- PLAYER-D-021: Player ofrece a Combat operaciones internas para leer/bloquear el personaje, aplicar recompensas y progreso, y marcar la muerte. Deben participar en la transacción externa de Combat (misma instancia y transaction manager); no hacen commit independiente ni permiten actualizar directamente campos reservados al cliente.
- PLAYER-D-022: Después de los preflight limpios, Player mantiene idempotentemente un índice no único `(user_id, alive)` para acelerar/bloquear la lectura de personajes vivos por cuenta. No limita personajes muertos ni reemplaza el lock transaccional Auth → Player.

## Requisitos funcionales

- PLAYER-001: crear un personaje con `classId` existente y nombre válido/único.
- PLAYER-002: consultar personaje propio desde `/players/me`.
- PLAYER-003: consultar por ID solo con ownership.
- PLAYER-004: listar ranking paginado con filtro de vida.
- PLAYER-005: permitir cambio de nombre propio y asignación de bonos validando balance de puntos.
- PLAYER-006: no exponer eliminación HTTP ni cambios directos a campos server-only.
- PLAYER-007: ofrecer a Combat consulta interna y operaciones atómicas de recompensas/experiencia/muerte.
- PLAYER-008: bloquear concurrentemente la creación de un segundo personaje vivo.
- PLAYER-009: detener experiencia/level-up en 50 sin detener recompensas de oro.

## Contrato HTTP objetivo

Todas las respuestas y errores usan `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`.

| Método y ruta | Auth/ownership | Request | Respuesta/errores |
|---|---|---|---|
| `POST /players` | JWT | `{classId,name}` | 201 personaje; 400 inválido; 404 clase ausente; 409 nombre duplicado/personaje vivo |
| `GET /players/me` | JWT | — | personaje vivo propio; 404 si no hay uno vivo |
| `GET /players/{playerId}` | JWT + ownership | — | detalle; 400 ID inválido, 403 ajeno, 404 ausente |
| `PATCH /players/{playerId}` | JWT + ownership | `{name}` | cambio de nombre; 400 inválido, 403 ajeno, 404 ausente, 409 nombre ocupado |
| `POST /players/{playerId}/stat-allocations` | JWT + ownership | incrementos enteros no negativos para `hpBonus`, `atkBonus`, `defBonus`, `staminaBonus`, `accuracyBonus`, `evasionBonus` | 200 actualiza bonos y descuenta puntos; 400 request inválido, 403 ajeno, 404 ausente, 409 puntos insuficientes/personaje muerto/overflow |
| `GET /players/ranking?page=1&limit=50&alive=true` | JWT | filtros | `{items,page,limit,total}`; 400 query inválida |

La asignación exige al menos un incremento positivo; la suma de incrementos no puede superar `freeStatPoints`. Cada campo omitido equivale a cero. No se expone DELETE ni actualización de campos server-only. El ranking no devuelve `userId`.

## Seguridad, reglas y concurrencia

- JWT obligatorio y ownership en detalle, PATCH y asignación.
- `userId` nunca viene del body; se deriva de Auth. `classId` solo se recibe en creación y debe existir en Class.
- Backend fija estado inicial y campos de progreso/recompensa. Solo una operación interna puede cambiar oro, experiencia, nivel y `alive`.
- PATCH externo solo cambia nombre. La asignación no admite modificar directamente `freeStatPoints`; comprueba saldo, aumenta bonos y descuenta puntos en la misma transacción.
- Serializar altas por cuenta con bloqueo de la fila Auth dentro de una transacción; verificar personaje vivo antes del insert.
- Nombre único global sin distinción de mayúsculas/minúsculas; no reutilizar nombres de personajes muertos.
- Al nivel 50 no agregar experiencia ni free points; oro continúa acumulándose dentro del rango.

## Persistencia y datos

Conservar el catálogo `player`, la tabla `player_class` y sus filas; JPA la mapea como `catalog="player"` usando el datasource existente del monolito, que conecta a la instancia MySQL compartida. No agregar unicidad a `user_id`: se permiten varios personajes muertos. Agregar un índice único sobre `LOWER(name)` después del preflight, compatible con MySQL 8, y un índice no único `(user_id, alive)` para el lookup/lock de personajes vivos. Antes de cambiar el esquema, detectar nombres duplicados case-insensitive y usuarios con varios personajes vivos; si existen, abortar el arranque con diagnóstico y sin borrar ni modificar datos. Ambos índices se crean de forma idempotente solo después de un preflight limpio. El máximo de un personaje vivo por usuario se garantiza mediante bloqueo de la fila Auth y lectura bloqueante de sus personajes vivos; MySQL no ofrece aquí una restricción parcial portable sobre `alive=true`.

La creación bloquea primero la fila del usuario Auth para serializar altas concurrentes y luego bloquea/relee el personaje vivo, si existe. Combat bloquea el personaje antes de simular y mantiene el lock hasta el commit; una creación concurrente espera ese lock y relee el estado tras el commit. Orden de locks: creación Auth → Player; Combat Player, sin tomar luego Auth. Las operaciones internas de Player se unen a la transacción de Combat.

## Dependencias

- Auth: identidad, fila de usuario y ownership.
- Class: validar `classId`; Combat consulta estadísticas de clase.
- Inventory: conserva referencias a `playerId` y consulta nivel.
- Tower: conserva progreso por `playerId`.
- Combat: consulta, recompensa y marca muerte mediante servicio interno transaccional.

## Requisitos no funcionales

- PLAYER-NFR-001: validar ownership para toda lectura/mutación privada.
- PLAYER-NFR-002: ranking paginado y acotado.
- PLAYER-NFR-003: transacciones/bloqueos evitan dos personajes vivos y pérdida de recompensas concurrentes.
- PLAYER-NFR-004: campos `INT` nunca se desbordan; operación que exceda máximo aborta sin guardar overflow.
- PLAYER-NFR-005: asignación de puntos no puede crear bonos sin descontar balance equivalente.

## Criterios de aceptación

- Crear requiere sesión, clase existente y nombre global único; backend establece todos los valores iniciales.
- No se crean dos personajes vivos simultáneamente; tras muerte confirmada se permite el siguiente.
- Una creación concurrente con una muerte espera el commit de Combat y reevalúa el personaje; no devuelve un rechazo prematuro por leer un estado anterior.
- Las filas existentes se mapean a los catálogos MySQL `auth`, `class` y `player` sin moverlas; los índices aprobados se aplican solo tras preflight limpio.
- El índice no único `(user_id, alive)` está presente para soportar la lectura bloqueante usada al serializar altas por cuenta.
- Muertos e historial se conservan; no existe eliminación.
- PATCH solo cambia nombre; asignación consume exactamente un punto por cada `+1`.
- Nivel 50 no sube más ni recibe XP/free points, pero conserva recompensas de oro.
- Ranking respeta filtro/orden/paginación y no revela datos de Auth.
- Errores usan el sobre JSON común.

## Plan original de implementación (completado)

1. Preflight de nombres duplicados y usuarios con múltiples vivos; detener sin borrar si existen.
2. Agregar unicidad de nombre autorizada.
3. Implementar creación/consulta/ranking y bloqueo por cuenta.
4. Implementar PATCH de nombre y asignación transaccional de stats.
5. Integrar Combat mediante operaciones internas.

## Sin preguntas funcionales pendientes

Las decisiones de Player quedaron definidas y la spec fue aprobada por el usuario el 2026-11-19; no quedan preguntas funcionales pendientes.

## Gate SDD

- [x] Creación, muerte permanente, ownership, ranking y valores iniciales definidos.
- [x] Cambios de nombre/asignación de puntos y límites definidos.
- [x] Contratos y errores documentados.
- [x] Spec aprobada por el usuario antes de implementar.
