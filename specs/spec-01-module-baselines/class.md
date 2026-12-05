# Spec: Class

- Estado: Aprobada por el usuario; implementación en el monolito completada
- Fecha: 2026-11-19
- Servicio de origen: `microservices/class`
- Spec relacionada: `auth.md`; decisiones globales en `PROJECT_DECISIONS.md`

> **Vigencia:** Esta spec conserva el diseño aprobado y la evidencia usada para implementar Class en el monolito. Las rutas `gateway/` y `microservices/` son referencias históricas al sistema de origen y no están presentes en esta rama.

## Objetivo

El módulo Class del monolito expone consultas de clases, modificadores y estadísticas escaladas, mantiene las fórmulas aprobadas, preserva datos e IDs y responde bajo el sobre HTTP global.

## Alcance

Incluye los endpoints GET observados, lectura de clases/modificadores, cálculo de estadísticas escaladas y bootstrap del catálogo. No incluye CRUD de clases, herramientas de administración, cambio de fórmula ni alteraciones de datos. Los consumidores internos usan llamadas Java locales.

## Evidencia relevada

Fuentes: controladores `gateway/src/class/controller/player-class.controller.ts` y `player-class-modifiers.controller.ts`; protos de `player_class` y `player_class_modifier`; implementaciones Java `PlayerClassServiceImpl`, `PlayerClassStatsServiceImpl`, `PlayerClassModifierServiceImpl`; fórmula `ScalateStatFormula.java`; schema `microservices/class/sql/init.sql`; carga YAML `application.yaml`.

La fórmula actual por estadística es `round((base + bonus) * modifier^level)`. Las rutas requieren JWT por middleware global. La carga actual ejecuta `saveAllFromResources`; `player_class.name` es único, pero `player_class_modifier.player_class_id` no tiene restricción única aunque el servicio espera un único conjunto de modificadores.

## Decisiones confirmadas

- CLASS-D-001: Nivel de cálculo entre 1 y 50. Nivel explícitamente vacío, no numérico, decimal, negativo o fuera del rango recibe 400. Si `level` se omite, default 1.
- CLASS-D-002: Bonos omitidos default 0. Bonos vacíos, no numéricos, decimales, negativos o mayores que `INT` reciben 400; el máximo es 2,147,483,647.
- CLASS-D-003: Se usa el sobre HTTP anidado `{data, message:{type,text}}` en respuestas exitosas y errores.
- CLASS-D-004: Cada clase tiene exactamente un conjunto de modificadores base; se autoriza una restricción única por `player_class_id`.
- CLASS-D-005: Clase ausente o sin modificadores devuelve 404; no calcular estadísticas de combate sin modificadores.
- CLASS-D-006: Modificadores menores que 1 se consideran inválidos, incluso si ya existen en la base o provienen de datos históricos; no se usan en cálculos.
- CLASS-D-010: Los modificadores persistidos deben ser finitos y mayores o iguales a 1. Si un resultado calculado excede el rango de `int` (-2,147,483,648..2,147,483,647), la solicitud responde 400; no se trunca ni se envuelve el valor.
- CLASS-D-007: Mantener fórmula actual, incluida la multiplicación por `modifier^1` al nivel 1.
- CLASS-D-008: La base de datos es fuente de verdad; el bootstrap solo inserta clases/modificadores faltantes y nunca sobrescribe ni borra filas existentes.
- CLASS-D-009: Antes de agregar unicidad, revisar duplicados. Si hay varias filas de modificadores para una clase, abortar el arranque con un diagnóstico accionable; no borrar ni alterar filas automáticamente. Tras un preflight limpio, aplicar la restricción única autorizada.

## Requisitos funcionales

- CLASS-001: listar clases con `id`, `name`, `description`, `critRate`, `critDamage`, `hp`, `atk`, `def`, `stamina`, `accuracy`, `evasion`.
- CLASS-002: obtener una clase por ID.
- CLASS-003: calcular estadísticas escaladas con la fórmula acordada y validaciones de nivel/bonos.
- CLASS-004: obtener el único conjunto de modificadores de la clase.
- CLASS-005: exigir JWT en todas las rutas.
- CLASS-006: insertar solo clases/modificadores faltantes al iniciar.

## Contrato HTTP objetivo

Toda respuesta exitosa o de error usa `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`.

| Método y ruta | Request | `data` objetivo | Errores principales |
|---|---|---|---|
| `GET /player-class` | — | `{classes:[...]}` | 401 |
| `GET /player-class/:id` | ID positivo | objeto de clase | 400 ID inválido; 404 clase ausente |
| `GET /player-class/scaled-stats/:id` | query opcional `hp`, `atk`, `def`, `stamina`, `accuracy`, `evasion`, `level` | `{scaledStats:{...}}` | 400 parámetros inválidos o resultado fuera de rango `int`; 404 clase/modificadores ausentes; 503 datos de modificadores inválidos |
| `GET /player-class-modifiers/:id` | ID de clase positivo | `{modifiers:{...}}` | 400 ID inválido; 404 clase/modificadores ausentes; 503 modificadores persistidos inválidos |

Bonos ausentes equivalen a cero y nivel ausente equivale a uno; un parámetro presente pero vacío es 400. Todas las respuestas/error llevan la envoltura global.

## Seguridad y validación

- JWT obligatorio; no hay ownership individual al consultar catálogo.
- ID de path debe ser entero positivo.
- Bonos enteros en [0, 2,147,483,647]; nivel entero en [1,50].
- Modificadores de datos deben ser finitos y >=1. Si un valor persistido es menor o no finito, fallar la operación con 503 y no continuar al cálculo.
- Detectar resultados escalados no finitos o fuera de rango `int` antes del cast; devolver 400 para no producir overflow/truncamiento.

## Persistencia y datos

Conservar schema `class`: `player_class` (PK autoincremental, nombre único, descripción, críticos y stats base) y `player_class_modifier` (FK a clase y ocho modificadores float). La base existente manda: si una clase por nombre existe, conservarla y no sobrescribir; insertar únicamente clases ausentes. Para una clase existente sin modificadores, insertar el conjunto faltante. Antes de agregar la restricción única por `player_class_id`, ejecutar preflight de duplicados; si existen, abortar el arranque con diagnóstico y no alterar filas. No se alteran datos existentes ni se borran filas automáticamente.

## Dependencias

- Auth protege las rutas externas.
- Player conserva `classId` como referencia lógica.
- Combat consulta stats escalados.
- Las llamadas internas serán Java local, no gRPC.

## Requisitos no funcionales

- CLASS-NFR-001: conservar la fórmula matemática existente.
- CLASS-NFR-002: validar entradas antes de cálculo.
- CLASS-NFR-003: arranques repetidos no duplican, sobrescriben ni cambian IDs existentes.

## Criterios de aceptación

- Listado, detalle, cálculo y modificadores responden con `data` en el sobre común.
- Fórmula de referencia y defaults coinciden con lo acordado.
- Vacíos, valores malformados, negativos y niveles >50 responden 400.
- Si la fórmula produce un resultado no finito o fuera del rango `int`, responder 400 sin truncar ni envolverlo.
- Clase/modificadores ausentes responden 404; ningún cálculo usa modificadores por defecto.
- Solicitudes sin JWT reciben 401.
- Bootstrap insert-only; duplicados preexistentes hacen fallar el arranque con diagnóstico y sin borrar ni alterar filas.

## Plan original de implementación (completado)

1. Revisar duplicados de modificadores y valores <1 en datos actuales.
2. Mantener entidades/tablas y configurar repositorios en el datasource del monolito.
3. Implementar bootstrap insert-only y restricción única tras preflight limpio.
4. Exponer controladores y validación acordados.
5. Extraer fórmula como servicio Java interno para Combat.

## Sin preguntas funcionales pendientes

Las decisiones de Class fueron respondidas. La restricción única requiere preflight de datos; ante duplicados el arranque se detiene sin borrar filas. El usuario aprobó la spec el 2026-11-19.

## Gate SDD

- [x] Límites, fórmula, overflow, errores, carga y unicidad definidos.
- [x] Contrato HTTP objetivo especificado.
- [x] Spec aprobada por el usuario el 2026-11-19 antes de implementar.
