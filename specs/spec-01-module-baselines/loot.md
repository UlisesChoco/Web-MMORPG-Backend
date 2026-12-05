# Spec: Loot

- Estado: Aprobada por el usuario; implementación en el monolito completada; datos de catálogo canónicos pendientes
- Fecha: 2026-11-19
- Servicio de origen: `microservices/loot`
- Spec relacionada: `auth.md`; decisiones globales en `PROJECT_DECISIONS.md`

> **Vigencia:** Esta spec conserva el diseño aprobado y la evidencia usada para implementar Loot en el monolito. Las rutas `gateway/` y `microservices/` son referencias históricas al sistema de origen y no están presentes en esta rama.

## Objetivo

El módulo Loot expone la consulta HTTP de tablas de drop y la tirada interna usada por Combat, preserva IDs y aplica la distribución acumulativa aprobada con una fila explícita de “sin drop”.

## Alcance

Incluye `GET /loot/drop-table/:enemyId` y el servicio interno de tirada para Combat. La tirada permanece interna; no se añade endpoint HTTP para ejecutarla. No incluye edición de tablas, Kafka ni nuevas colas.

## Evidencia relevada

Fuentes: `gateway/src/loot/controller/loot.controller.ts`, proto/gateway client Loot, Java `EnemyItemDropServiceImpl`, `LootDTO`, `EnemyItemDropEntity`, `EnemyItemDropResource`; `microservices/loot/sql/init.sql`, `application.yaml` y `LootApplicationRunner`.

La ruta GET actual requiere JWT y devuelve `{dropTable:[{itemId,dropChance}]}`. Si no hay filas, el servicio devuelve éxito vacío aunque README dice 404. `rollEnemyLoot(enemyId)` consulta filas sin orden explícito y hace una tirada independiente de `Math.random()` por fila; devuelve el primer item cuya tirada cumple `roll <= probability`; si ninguno pasa, `LootDTO` devuelve `dropped=false` e `itemId=null`. La distribución depende del orden y los valores no se validan.

La tabla SQL es `loot.enemy_item_drop(id BIGINT AUTO_INCREMENT, enemy_id BIGINT NOT NULL, item_id BIGINT NOT NULL, probability FLOAT NOT NULL)`. Java usa `Float`. No existen FKs cross-schema. `LootApplicationRunner` carga YAML con `saveAll` al inicio, lo que puede duplicar registros. Se deben validar referencias a World/Inventory y evitar pasar un item inexistente a Combat.

## Decisiones confirmadas

- LOOT-D-001: La tirada se mantiene interna para Combat; HTTP solo expone consulta de drop table.
- LOOT-D-002: La tirada usa una sola muestra aleatoria, recorre items por ID ascendente y devuelve el primer intervalo acumulado que contiene la muestra.
- LOOT-D-003: Las probabilidades de item suman entre 0 y 1; una fila `item_id=NULL` por enemigo representa el residual `1-suma(items)`, por lo que la suma incluyendo no-drop es 1.
- LOOT-D-004: Si el enemigo no existe o no tiene tabla, la consulta HTTP responde 404.
- LOOT-D-005: La consulta HTTP requiere JWT como en el sistema actual.
- LOOT-D-006: YAML usa IDs explícitos/estables de registros de drop; al iniciar se insertan solo los faltantes y nunca se sobrescriben ni borran los existentes.
- LOOT-D-007: Si una fila persistida referencia un enemyId inexistente en World o itemId inexistente en Inventory, la consulta y la tirada interna fallan con 404 conforme a la regla de referencias de World. Una referencia inexistente declarada en YAML aborta el arranque.
- LOOT-D-008: Mantener `FLOAT` en SQL y `Float` en Java para preservar el esquema y su precisión; JSON expone un número.
- LOOT-D-009: Respuestas usan el sobre global anidado `{data, message:{type,text}}`; el endpoint de consulta envuelve el payload de tabla en `data`.
- LOOT-D-010: La tirada usa una sola muestra aleatoria `r` en [0,1), acumula probabilidades de items por ID ascendente y devuelve el primer intervalo que contiene `r`; la fila no-drop es el residual `1 - suma(probabilidades de items)`. La suma de items debe estar entre 0 y 1.
- LOOT-D-011: Se permite `item_id=NULL` para identificar la fila explícita de no-drop; su probabilidad es el residual. Se autoriza este cambio mínimo de esquema. Debe existir esa fila por enemigo; si la suma de items es 1, la fila no-drop queda con probabilidad 0.

## Requisitos funcionales

- LOOT-001: consultar tabla de drops por enemyId.
- LOOT-002: devolver `itemId` y `dropChance` de cada fila, incluyendo una fila `itemId=null` con el residual no-drop.
- LOOT-003: permitir que Combat ejecute la tirada mediante servicio Java interno.
- LOOT-004: devolver como máximo un item por tirada; si resulta “sin drop”, responder internamente con `dropped=false` e `itemId=null`, sin llamar a Inventory con un ID sentinel/default.
- LOOT-005: mantener IDs de enemigos e items referenciados por World/Inventory.
- LOOT-006: validar `enemyId` como entero positivo; formato inválido => 400.
- LOOT-007: rechazar configuración con probabilidad fuera de rango o suma superior a 1; una referencia inválida en YAML aborta el arranque; referencias inválidas ya persistidas responden 404 al consultarse o tirarse.

## API HTTP objetivo

Todas las respuestas exitosas y de error usan `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`.

| Método y ruta | Entrada | Respuesta/semántica |
|---|---|---|
| `GET /loot/drop-table/{enemyId}` | ID entero positivo | 200 con `data.dropTable: [{itemId, dropChance}]`; 400 ID inválido; 404 enemy ausente, tabla sin filas o referencia inválida |

No existe ruta HTTP de tirada. Todos los endpoints de Loot requieren JWT.

## Seguridad y validación

- JWT obligatorio para la consulta HTTP.
- No hay ownership de jugador: la tabla se consulta por enemigo.
- Cada `dropChance` de item debe estar en rango [0,1]; la suma de items no supera 1 según la configuración aprobada.
- Para una referencia lógica a Enemy o Item ausente, fallar la consulta con 404.
- Si el resultado interno es no-drop, `itemId` queda null y Combat no invoca Inventory.

## Persistencia y datos

Conservar tabla `loot.enemy_item_drop`, sus IDs de filas existentes y referencias actuales. Crear YAML independiente de drops con ID explícito estable por fila. El bootstrap agrega registros cuyo ID no exista; no modifica ni elimina filas ya existentes. Mantener `FLOAT`/`Float`. La tabla actual tiene `item_id NOT NULL`; aplicar el cambio mínimo autorizado para permitir NULL, preservando filas y valores existentes. La BD actual está vacía.

El usuario autorizó permitir `item_id=NULL` únicamente en la fila no-drop. Esta es la modificación mínima necesaria; no se usan IDs sentinel.

## Dependencias

- Combat llama a la tirada interna; si hay item, Inventory lo agrega al jugador.
- World mantiene los enemigos; Inventory mantiene el catálogo de items.
- Integrar Combat, Inventory y World mediante llamadas Java locales.

## Requisitos no funcionales

- LOOT-NFR-001: el resultado es reproducible con orden estable definido.
- LOOT-NFR-002: la configuración inválida no debe cargarse silenciosamente ni producir una tabla con probabilidades >1.
- LOOT-NFR-003: el seed repetido no duplica, renumera, sobrescribe ni elimina registros.

## Criterios de aceptación

- Consulta de drop table requiere JWT, valida ID y devuelve 404 para enemigo ausente, tabla ausente o referencias rotas.
- Los drops se exponen en orden ascendente por ID estable.
- La tirada entrega como máximo un item y no usa valores default si no hay drop.
- Configuración respeta la suma y probabilidad acordadas y contiene fila no-drop por enemigo.
- Reinicios insertan faltantes sin cambiar registros ni IDs existentes.
- Combat y Loot se comunican internamente, sin endpoint HTTP de tirada.

## Plan original de implementación (completado)

1. Aplicar validación de probabilidades, fila no-drop nullable y orden determinista por ID.
2. Añadir validación de configuración y orden estable por ID.
3. Implementar carga YAML insert-only con IDs estables.
4. Migrar la consulta HTTP bajo JWT y envolver respuesta/errores.
5. Conectar Combat con la operación interna y asegurar que `itemId=null` no se agrega a Inventory.

## Decisiones funcionales ya confirmadas

Confirmado: se usa una sola tirada acumulativa por ID ascendente, con residual no-drop.
Confirmado: se autoriza permitir `item_id=NULL` en la fila no-drop, con probabilidad residual. No se usarán IDs sentinel.

## Aclaraciones resueltas antes de implementar (2026-11-20)

La configuración legada `microservices/loot/src/main/resources/application.yaml` define enemy `1` con item `1` (0.7), item `2` (0.6), item `3` (0.5) e item `4` (0.1). La suma es 1.9 y contradice LOOT-D-003/LOOT-007. Además, el catálogo actual de Inventory solo define items `1` y `2`; World no define enemigos; el usuario decidió no inventar items `3` y `4`. No se deben normalizar probabilidades ni inventar referencias canónicas.

El preflight read-only de MySQL se completó desde el agente principal: `loot.enemy_item_drop` contiene 0 filas, no tiene filas no-drop ni probabilidades inválidas, y `item_id` actualmente es `NOT NULL`. Por estar vacía, no hay IDs de Loot existentes que preservar. La consulta inicial de DevOps recibió `permission denied` de Docker Desktop, pero la lectura se completó después sin modificar contenedores ni datos.

Decisiones tomadas por el usuario:

1. **LOOT-D-012 — Catálogo inicial:** se deja `loot/drops.yaml` vacío hasta contar con IDs canónicos de World/Inventory y probabilidades válidas. No se normalizan ni inventan los datos legacy (1, 2, 3 y 4; 0.7, 0.6, 0.5 y 0.1). El catálogo vacío significa que GET y la tirada interna devuelven not-found hasta que se configure una tabla válida.
2. **LOOT-D-013 — Referencias inválidas:** una referencia inexistente declarada en YAML es un error de configuración y aborta el arranque antes de insertar catálogo. Una referencia inválida que ya exista en la BD se conserva, pero GET y la tirada interna devuelven 404; la tirada nunca otorga un item inválido.
3. **LOOT-D-014 — Campo HTTP:** conservar el nombre de gateway `dropChance` dentro de cada fila de `data.dropTable`, también para `{itemId:null, dropChance:<residual>}`.
4. **LOOT-D-015 — Tabla ausente en la tirada interna:** una tabla inexistente produce not-found también en la operación interna. `dropped=false, itemId=null` solo se devuelve cuando existe una tabla válida y resulta seleccionada su fila explícita no-drop.

El orden aleatorio se interpretará como intervalos semiabiertos `[inicio, fin)`, comparando `r < acumulado` para `r` uniforme en `[0,1)`, de modo que las probabilidades cero nunca seleccionen un item.

## Estado actual del catálogo

La tabla `loot.enemy_item_drop` está vacía. El YAML de Loot se crea separado y vacío; no se incluyen las cuatro filas legacy porque sumarían 1.9 y refieren un enemigo aún ausente de World y los items 3/4 ausentes de Inventory. Las filas de no-drop se agregarán cuando existan tablas de drop canónicas; no se inventa una fila huérfana sin enemigo.

## Gate SDD

- [x] Datos iniciales y preflight de filas/IDs existentes resueltos sin alterar ni inventar catálogo.
- [x] Semántica de referencias inválidas en YAML/persistencia/tirada interna confirmada.
- [x] Nombre del campo HTTP y manejo de tabla ausente en tirada interna confirmados.
- [x] Alcance HTTP, autenticación y política general YAML definidos.
- [x] Algoritmo de selección y fila no-drop resueltos sin ambigüedad.
- [x] Representación no-drop aprobada sin filtrar IDs sentinel a Inventory.
- [x] Spec aprobada y aclaraciones nuevas cerradas antes de comenzar.
