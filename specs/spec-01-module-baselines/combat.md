# Spec: Combat

- Estado: Aprobada por el usuario; implementación en el monolito completada (autorizada el 2026-11-20)
- Fecha: 2026-11-19
- Servicio de origen: `microservices/combat`
- Spec relacionada: `auth.md`; decisiones globales en `PROJECT_DECISIONS.md`

> **Vigencia:** Esta spec conserva el diseño aprobado y la evidencia usada para implementar Combat en el monolito. Las rutas `gateway/` y `microservices/` son referencias históricas al sistema de origen y no están presentes en esta rama.

## Objetivo

El módulo Combat del monolito procesa combates, historial y replay de fatalidades. El flujo es atómico, idempotente y exclusivo por personaje, conserva las reglas aprobadas y usa llamadas Java internas entre módulos.

## Mecánica central que debe preservarse: Stamina

**La Stamina es una mecánica core del combate, no un detalle secundario.** Cada ataque reduce Stamina, incluso si falla. Al agotarse, el personaje todavía puede atacar, pero su rendimiento se degrada; por eso las peleas largas se vuelven más intensas. El módulo conserva esta relación y el orden en que se aplican las acciones y el coste de Stamina.

En la implementación actual, el factor se calcula como `0.4 + 0.6 * sqrt(clamp(stamina / maxStamina, 0, 1))`. Ese factor afecta accuracy efectiva (`accuracy * factor`), daño (`0.7 + 0.3 * factor`), y probabilidad efectiva de crítico (`critRate / 100 * factor`). La evasion efectiva usa `evasion * (0.6 + 0.4 * factor)`. El coste de cada ataque es `round(4 + ATK / 25)` y la Stamina no baja de cero. Por lo tanto, a Stamina cero todavía se puede actuar, pero con el factor mínimo de `0.4`.

El jugador calcula su acción y paga su coste antes de que el enemigo calcule la suya; por ello, la Stamina reducida del jugador ya afecta la evasion que el enemigo encuentra en ese mismo turno. Ambos daños se aplican después de calcular las dos acciones.

## Alcance

Incluye proceso jugador-enemigo, historial por jugador, conteo de victorias, lista pública de combates recientes, replay fatal público y lista pública de fatalidades recientes. Integra Player, World, Class, Inventory y Loot. No incluye Kafka ni endpoint HTTP de tirada Loot.

## Evidencia relevada

Fuentes: controladores `gateway/src/combat/controller/*`, DTO `ProcessCombatDTO`, mappers/protos `combat.proto`, `combat_history.proto`, `fatal_combat_replay.proto`; SQL `microservices/combat/sql/init.sql`; Java Combat/history/replay; clientes gRPC Player/World/Class/Loot/Inventory.

El flujo consulta jugador, bonos Inventory, stats Class y enemigo World; simula turnos; al ganar aplica oro/experiencia y agrega el item de Loot si existe; al morir guarda replay e historia y marca al jugador muerto. La ronda final actual puede aplicar acciones de ambos contendientes aun cuando una ya sea letal. Probabilidad de impacto se limita a 5–95%, stamina baja hasta cero y fórmulas/orden están en Java. Actualmente no se comprueba `alive` antes del combate.

La implementación actual usa compensaciones parciales no atómicas: puede borrar historia/replay sin revertir recompensas. `combat_history` contiene playerId, enemyId, totalTurns, was_fatal y fecha DATE sin FKs; `fatal_combat_replay` referencia history, almacena `turns` como longtext; JPA modela OneToOne, aunque el SQL no define unicidad.

## Decisiones confirmadas

- COMBAT-D-001: Todo el flujo es atómico: resultado, historial/replay, estado alive y recompensas Player/Inventory se confirman juntos o se revierten juntos.
- COMBAT-D-002: Un personaje muerto (`alive=false`) no puede iniciar otro combate; la muerte es permanente.
- COMBAT-D-003: No se permiten combates simultáneos para el mismo personaje, incluso contra enemigos distintos. Un intento mientras hay uno activo devuelve 409.
- COMBAT-D-004: `POST /combat/process` exige `Idempotency-Key` UUID y persiste la clave/resultado. Un retry completado con mismo key/payload devuelve el resultado anterior sin recompensar otra vez; mismo key con payload distinto devuelve 409. Un retry concurrente devuelve 409.
- COMBAT-D-005: El frontend no puede procesar una segunda pelea paralela para el personaje, incluso si cambia `enemyId`; exclusión mediante mecanismo no bloqueante por personaje en la base compartida, sin componentes externos.
- COMBAT-D-006: Replay fatal se identifica por `combatId` y es público incluso para no autenticados.
- COMBAT-D-007: Listas de combates recientes y fatalidades recientes son públicas. Exponen nombre, nivel y datos de combate, no `playerId`, `userId`, email ni datos de cuenta.
- COMBAT-D-008: Historial por jugador y conteo de victorias siguen autenticados y con ownership.
- COMBAT-D-009: Paginación de historial/listas usa `page` desde 1, `limit` default 50, máximo 100, orden fecha DESC e ID DESC para desempate.
- COMBAT-D-010: Si Loot devuelve `itemId=null`/no-drop, no llamar a Inventory ni usar IDs por defecto.
- COMBAT-D-011: Mantener en el monolito las reglas y fórmulas observadas, incluyendo límites de hit, stamina y acciones simultáneas del turno final.
- COMBAT-D-012: La respuesta HTTP usa el sobre global anidado `{data, message:{type,text}}`; errores también lo usan.
- COMBAT-D-013: ID de enemigo/jugador/replay inválido => 400; recurso inexistente o referencias requeridas ausentes => 404; jugador ajeno => 403; muerto, combate simultáneo, clave en uso o clave reutilizada con payload distinto => 409.
- COMBAT-D-014: Al nivel 50 no otorgar experiencia ni puntos de nivel; continuar otorgando oro dentro del máximo permitido. El campo `loot.experience` de la respuesta informa la experiencia efectiva otorgada, por lo que vale `0` si el jugador ya está en nivel 50.
- COMBAT-D-015: Preservar Stamina como mecánica central: cada ataque consume `round(4 + ATK / 25)` hasta un mínimo de cero, incluso si falla; el factor derivado de Stamina sigue afectando accuracy, evasion, daño y probabilidad de crítico con las fórmulas documentadas arriba. Mantener el orden actual de cálculo/coste/aplicación de acciones.
- COMBAT-D-016: Un combate fatal serializa `loot` como objeto con `gold=0`, `experience=0` e `itemId=null`, preservando el DTO de resultado sin inventar recompensas.

## Requisitos funcionales

- COMBAT-001: procesar combate para jugador propio contra enemigo existente.
- COMBAT-002: tomar bloqueo exclusivo del personaje y comprobar `alive=true` antes de simular.
- COMBAT-003: persistir resultado/historial/replay y actualizar muerte/recompensas en una transacción única.
- COMBAT-004: otorgar recompensas exactamente una vez; a nivel 50, XP=0 y el oro se mantiene. La experiencia devuelta debe coincidir con la recompensa efectiva aplicada.
- COMBAT-005: consultar historial de jugador propio con paginación.
- COMBAT-006: consultar conteo de victorias de jugador propio.
- COMBAT-007: exponer listas recientes públicas y sin identificadores/datos de cuenta.
- COMBAT-008: exponer replay por `combatId` públicamente, incluso sin JWT.
- COMBAT-009: usar servicios Java internos para Player, World, Class, Inventory y Loot; sin gRPC.
- COMBAT-010: no llamar a Inventory cuando el resultado de Loot no contiene item.

## Contrato HTTP objetivo

Todas las respuestas exitosas y de error usan `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`.

| Método y ruta | Auth | Request/filtros | `data` / semántica |
|---|---|---|---|
| `POST /combat/process` | JWT + ownership | `{playerId,enemyId}`, header `Idempotency-Key: UUID` | 200 resultado `{combatId,wasFatal,totalTurns,turns,loot}`; loot es `{gold:0,experience:0,itemId:null}` si fue fatal; 409 combate/key en curso; mismo key completado devuelve respuesta guardada |
| `GET /combat-history/by-player/{playerId}?page=1&limit=50` | JWT + ownership | paginación | historia del jugador |
| `GET /combat-history/win-count/{playerId}` | JWT + ownership | — | `{winCount}` |
| `GET /combat-history/recent?page=1&limit=50` | Público | paginación | lista con playerName, playerLevel y datos del combate; sin playerId |
| `GET /fatal-combat-replay/{combatId}` | Público | combatId entero | replay de turnos asociado a ese combate fatal |
| `GET /fatal-combat-replay/recent-fatalities?page=1&limit=50` | Público | paginación | lista con playerName, playerLevel y datos del combate; sin playerId |

`page >= 1`, `1 <= limit <= 100`, default `limit=50`. Orden por fecha descendente y luego ID descendente. Las rutas públicas no requieren cookie JWT; el resto sí.

## Seguridad y validación

- Validar ownership del jugador para iniciar combate, historia privada y conteo de victorias.
- Validar IDs positivos, `page`, `limit` y UUID de idempotencia.
- Permitir el header `Idempotency-Key` en CORS para las solicitudes del frontend.
- Replay y recientes no exponen `userId`, email ni `playerId`.
- Comprobar enemigo en World y que jugador esté vivo bajo exclusión antes de simular.
- La clave idempotente se guarda con alcance de usuario/personaje y hash del payload para detectar reutilización incorrecta.

## Persistencia y transacciones

Los repositorios de los módulos comparten la base del monolito. Todo resultado y sus efectos a Player/Inventory, historial y replay se escriben en la misma transacción; fallo interno implica rollback completo. Persistir `Idempotency-Key`, hash del request y resultado serializado (por ejemplo, tabla `combat_idempotency` con unicidad por usuario+key) para reproducir la respuesta de un retry completado. Un mecanismo no bloqueante de exclusión por jugador devuelve 409 si ya existe combate en curso. Cualquier estructura adicional será tabla/índice MySQL dentro del monolito, no un componente externo. Consultar la clave idempotente y validar payload antes de comprobar si el jugador sigue vivo, para que un retry del combate fatal reciba la respuesta ya guardada.

## Dependencias

- Player: datos, recompensas, alive/mark-dead y exclusión del personaje.
- World: enemigo y stats.
- Class: stats escalados.
- Inventory: bonos y agregar item.
- Loot: drop/tirada interna.
- Todas pasan a llamadas locales Java.

## Requisitos no funcionales

- COMBAT-NFR-001: no persistir resultados parciales.
- COMBAT-NFR-002: idempotencia por clave evita recompensas duplicadas en retries.
- COMBAT-NFR-003: límite/paginación protege memoria y latencia.
- COMBAT-NFR-004: mantener fórmulas y serialización actual salvo cambios acordados.
- COMBAT-NFR-005: concurrencia exclusiva para todos los combates del mismo personaje, cualquiera sea el enemigo.

## Criterios de aceptación

- Jugador solo puede iniciar combate como personaje propio y vivo.
- Fatalidad deja al personaje muerto, crea replay/historial, y otra request recibe 409 hasta terminar; después el muerto no puede volver a luchar.
- Un mismo personaje no pelea simultáneamente contra dos enemigos.
- Un retry completado con la misma Idempotency-Key y payload devuelve el mismo resultado sin reaplicar oro, XP o items.
- Errores en cualquier módulo revierten todas las escrituras del combate.
- Los endpoints públicos funcionan sin JWT y no exponen IDs de jugador ni datos de cuenta.
- Historial/win-count privados requieren ownership; recent/replay usan status/fields acordados.
- Un no-drop no llama a Inventory.
- Fórmulas, stamina y orden terminal conservan el comportamiento actual.
- La Stamina se reduce por cada ataque (incluidos fallos), nunca es negativa y al bajar reduce los valores efectivos de accuracy, evasion, daño y crítico según sus fórmulas actuales; el orden del turno conserva el efecto sobre la acción enemiga del mismo turno.

## Plan original de implementación (completado)

1. Implementar exclusión por personaje e idempotencia persistida.
2. Delimitar transacción única sobre Combat, Player, Inventory y replay/historia.
3. Migrar fórmulas y resultado conservando comportamiento.
4. Integrar los servicios Java internos que reemplazan a los antiguos clientes gRPC.
5. Implementar endpoints públicos/privados y paginación bajo sobre común.
6. Revisar permisos y exposición de datos antes de aprobar la spec.

## Sin preguntas funcionales pendientes

Las decisiones funcionales de Combat fueron respondidas. La spec debe recibir aprobación final antes de implementar.

## Gate SDD

- [x] Transacción, exclusión, idempotencia, muerte y Loot definidos.
- [x] Privacidad, endpoints públicos y campos expuestos definidos.
- [x] Paginación, orden y sobre HTTP definidos.
- [x] Spec aprobada antes de implementar.
