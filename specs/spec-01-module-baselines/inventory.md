# Spec: Inventory

- Estado: Aprobada por el usuario; implementación en el monolito completada (aprobada el 2026-11-19)
- Fecha: 2026-11-19
- Servicio de origen: `microservices/inventory`
- Spec relacionada: `auth.md`; decisiones globales en `PROJECT_DECISIONS.md`

> **Vigencia:** Esta spec conserva el diseño aprobado y la evidencia usada para implementar Inventory en el monolito. Las rutas `gateway/` y `microservices/` son referencias históricas al sistema de origen y no están presentes en esta rama.

## Objetivo

Migrar catálogo de items, inventario por jugador, equipamiento y bonos al monolito Java. Preservar esquema y datos existentes; cerrar ownership indirecto por `inventoryItemId`; obtener el nivel desde Player; y corregir el bono de HP.

## Alcance

Incluye endpoints HTTP de lectura y mutación para inventarios, endpoints de lectura del catálogo y servicios internos de Inventory usados por Combat. No incluye comercio, crafting, datos nuevos externos ni alteraciones de filas. La API usa rutas y verbos REST; el frontend puede actualizarse.

## Evidencia relevada

Fuentes: controladores `gateway/src/inventory/controller/{inventory.controller.ts,item.controller.ts}`, DTOs/mappers/protos; Java `PlayerInventoryItemServiceImpl`, repositorios, entidades y mappers; esquema `microservices/inventory/sql/init.sql`, configuración `application.yaml` y `InventoryApplicationRunner`.

El gateway valida ownership del `playerId`, pero remove/equip/unequip operan luego solo sobre `inventoryItemId`, sin verificar que la fila pertenezca al jugador enviado. El servicio permite duplicados: hay chequeo de repositorio, pero no se invoca. Equipar actualmente usa `playerLevel` del cliente, exige slot distinto de NONE y desequipa cualquier otro item del mismo slot. Desequipar una fila ya desequipada falla. Los bonos se agregan entre los items equipados, pero el mapper no copia/suma `hpBonus`, así que HP termina en cero.

El runner guarda items desde YAML al iniciar mediante `saveAll`. El README discrepa del código respecto a inventario vacío (el código devuelve lista vacía) y ciertos errores de negocio (varios terminan como INTERNAL/503). El diseño implementado define respuestas HTTP deterministas.

## Decisiones confirmadas

- INV-D-001: Se permiten múltiples copias del mismo item en el inventario de un jugador; no aplicar unicidad por `playerId`+`itemId`.
- INV-D-002: El request no acepta `playerLevel`; el backend lo obtiene desde Player antes de equipar.
- INV-D-003: Corregir `hpBonus` para propagarlo y sumarlo en las respuestas/cálculos de bonos.
- INV-D-004: Errores: 400 para entrada inválida, 404 para jugador/item de inventario/catálogo ausente, 409 para transición incompatible (por ejemplo, nivel insuficiente); 403 cuando el jugador o la fila de inventario no pertenece al usuario.
- INV-D-005: Reemplazar rutas/verbos actuales por recursos REST, según la tabla objetivo de abajo.
- INV-D-006: Usar política de catálogo como World: cargar desde YAML al iniciar, insertar solo items faltantes, no sobrescribir ni borrar registros existentes, y preservar IDs.
- INV-D-007: Las operaciones por item conservan `playerId` en la ruta y validan que `inventoryItemId` pertenezca a ese mismo jugador y que el jugador pertenezca al usuario autenticado.
- INV-D-008: Los parámetros/enum/slot inválidos reciben 400.
- INV-D-009: Incluir siempre bonuses de críticos en el cálculo de equipo.
- INV-D-010: Equipar un item ya equipado es idempotente; equipar otra copia de slot coincidente reemplaza el equipo anterior del slot. Desequipar el equipo ya ausente también se trata como éxito idempotente.
- INV-D-011: La respuesta HTTP usa el sobre global `{data, message:{type,text}}`, también para errores; `data` es `null` cuando no hay payload.

## Requisitos funcionales

- INV-001: listar inventario de un jugador propio.
- INV-002: listar items equipados de un jugador propio.
- INV-003: agregar al inventario un item existente del catálogo, creando una fila no equipada; se permiten copias múltiples.
- INV-004: remover una fila de inventario solo si pertenece al jugador autorizado.
- INV-005: equipar un item propio, validar su nivel requerido contra el nivel real de Player y reemplazar otro item equipado del mismo slot.
- INV-006: desequipar un item propio.
- INV-007: consultar suma de bonos equipados incluyendo HP, ataque, defensa, stamina, accuracy, evasion, critRate y critDamage.
- INV-008: consultar catálogo filtrando por nivel requerido y slot.
- INV-009: permitir a Combat consultar bonos y agregar loot mediante servicios Java internos.
- INV-010: validar ownership tanto del `playerId` como de la fila identificada por `inventoryItemId`.

## Contrato HTTP objetivo

Toda respuesta exitosa o de error usa `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`.

| Método y ruta objetivo | Entrada | Respuesta/semántica |
|---|---|---|
| `GET /players/{playerId}/inventory` | — | lista de items del jugador propio |
| `GET /players/{playerId}/inventory/equipped-items` | — | lista de items equipados |
| `POST /players/{playerId}/inventory/items` | `{itemId}` | agrega una copia no equipada; 201 y `data` incluye `inventoryItemId` |
| `DELETE /players/{playerId}/inventory/items/{inventoryItemId}` | — | remueve la fila; éxito con `data:null` |
| `PUT /players/{playerId}/inventory/items/{inventoryItemId}/equipment` | — | equipa; idempotente para el mismo item |
| `DELETE /players/{playerId}/inventory/items/{inventoryItemId}/equipment` | — | desequipa; idempotente si ya estaba desequipado |
| `GET /players/{playerId}/inventory/equipment-bonuses` | — | bonos agregados, incluyendo HP y críticos |
| `GET /items?requiredLevel={n}&onlyHigherThan={bool}&slot={slot}` | `requiredLevel` y `onlyHigherThan` obligatorios; `slot` opcional | items de catálogo filtrados |

Todos los endpoints requieren JWT. `playerId` debe ser entero positivo. El level de equipamiento se lee del Player en servidor; no se acepta en body/query. ID inválido o enum inválido => 400; jugador/item inexistente => 404; jugador ajeno o `inventoryItemId` que no corresponde al `playerId` de la ruta => 403; nivel insuficiente => 409. `requiredLevel` debe ser entero >=0 y `onlyHigherThan` booleano obligatorio; `slot` es opcional. Inventario vacío devuelve 200 con lista vacía.

## Seguridad y ownership

- Todas las rutas están protegidas por JWT.
- Para cada `playerId`, comprobar ownership usando la identidad de la sesión.
- Para cada `inventoryItemId`, cargar la fila y verificar que `row.playerId == playerId` de la ruta antes de leer o mutar. Un desajuste devuelve 403.
- Operaciones internas de Combat usan una interfaz interna confiable y no simulan identidad HTTP.
- Nunca confiar en nivel enviado por cliente; tomarlo de Player.

## Persistencia y datos

Conservar `inventory.item` y `inventory.player_inventory_item`; item tiene FK a catálogo y playerId es scalar sin FK a Player. No agregar unicidad por jugador/item.

Cargar catálogo de items desde YAML al iniciar el monolito. El YAML debe contener IDs estables de items usados por World, Loot y Combat. Insertar filas faltantes por ID; si ya existe un item con ese ID, no actualizar ni borrar ninguno de sus valores. Datos parcialmente presentes se completan con filas YAML ausentes.

## Dependencias

- Player: ownership y nivel real del personaje.
- World: productos NPC referencian `itemId` y precios.
- Loot: tablas de drop referencian item IDs.
- Combat: consulta bonos y agrega items al ganar.
- Todos los llamados internos pasan de gRPC a Java local.

## Requisitos no funcionales

- INV-NFR-001: ninguna mutación afecta inventario ajeno por manipulación de IDs.
- INV-NFR-002: cambio de equipo del mismo slot es transaccional y deja como máximo un item equipado en ese slot.
- INV-NFR-003: operaciones PUT/DELETE de equipamiento son idempotentes.
- INV-NFR-004: carga repetida del catálogo no cambia filas existentes, no duplica IDs y conserva referencias.

## Criterios de aceptación

- Usuario no puede listar ni alterar inventario ajeno; ownership indirecto de `inventoryItemId` se valida.
- Se permiten copias múltiples del mismo item.
- Nivel de equipamiento proviene de Player; no puede falsificarse desde el cliente.
- HP y críticos se incluyen en bonos; las sumas coinciden con los items equipados.
- Equipar el mismo item y desequipar un item ya no equipado son operaciones idempotentes.
- Catálogo e inventario vacío siguen la política HTTP acordada.
- Arranques repetidos insertan solo filas faltantes, sin alterar datos/IDs existentes.
- Combat usa servicios internos y aplica el item correcto.

## Plan original de implementación (completado)

1. Mantener tablas actuales y mapear entidades/repositorios al datasource del monolito.
2. Cargar items YAML con IDs estables e inserción exclusiva de faltantes.
3. Implementar las rutas REST propuestas y envoltura HTTP común.
4. Implementar validación de ownership directa e indirecta.
5. Consultar Player para nivel y asegurar transacción al cambiar equipo.
6. Corregir el mapeo/suma de HP y verificar todos los bonos.
7. Conectar Combat, Loot y World mediante llamadas Java internas.

## Datos de catálogo confirmados

La spec fue aprobada por el usuario el 2026-11-19. Tras revisar los datos fuente, el usuario confirmó el 2026-11-20 sembrar solo los dos items definidos en el YAML de Inventory: asignar ID 1 a “Espada de madera” e ID 2 a “Pechera de cuero”, según el orden de la configuración actual. El monolito debe insertar cada fila solo si falta ese ID y nunca sobrescribir ni borrar una fila existente.

El YAML de Loot también referencia `itemId` 3 y 4, pero el repositorio no contiene sus datos fuente. No inventar ni sembrar esos items, ni modificar filas existentes con esos IDs. Si faltan, permanecen ausentes hasta que se apruebe una fuente de datos para ellos.

## Gate SDD

- [x] Duplicados, nivel real, HP, críticos, ownership y códigos HTTP definidos.
- [x] Política de carga de catálogo e IDs preservados definida para los items 1 y 2; no inventar items 3 y 4.
- [x] Contrato REST propuesto y envoltura global documentados.
- [x] Spec aprobada por el usuario antes de implementar.
