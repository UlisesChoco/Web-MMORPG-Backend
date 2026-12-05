# Decisiones de migración: Web MMORPG

Este documento registra las decisiones acordadas para migrar el backend actual a un monolito modular. Debe consultarse al redactar y revisar cada spec de módulo.

## Objetivo

Reemplazar el gateway NestJS y los microservicios Java/gRPC por una aplicación monolítica escrita en Java que exponga por HTTP las funcionalidades que necesita el MMORPG Web. La migración será funcionalmente 1 a 1, con límites de módulo explícitos para conservar la separación conceptual actual.

## Decisiones acordadas

1. **Lenguaje:** el monolito se implementará en Java. Las referencias a Kotlin serían incorrectas. Java 17 es la versión del backend actual y el punto de partida documentado; cualquier cambio de versión debe acordarse expresamente antes de implementarlo.
2. **Alcance funcional:** trasladar las funcionalidades actuales de Auth, Player, Class, Inventory, Combat, Loot, Tower y World al monolito, conservando sus responsabilidades como módulos.
3. **Comunicaciones:** HTTP será la interfaz del MMORPG con el monolito. Las llamadas entre módulos serán internas, sin gRPC. Kafka no forma parte de esta etapa; queda como posibilidad futura.
4. **Persistencia y datos:** preservar la estructura actual de persistencia y no migrar datos. Evitar cambios profundos de esquema durante el pasaje. Las specs deberán precisar cómo se conectará cada módulo a la estructura actual y qué cambios mínimos son indispensables.
5. **Contrato HTTP:** partir de las rutas y comportamientos existentes del gateway para facilitar la transición. Se pueden proponer cambios de verbos HTTP, DTOs o estructura si mejoran el diseño; el frontend puede requerir ajustes. Evitar cambios duros en el backend que aumenten el riesgo de migración.
6. **Autorización:** cerrar la brecha de ownership como parte de la migración. Cada operación sobre un recurso perteneciente a un jugador debe comprobar que el usuario autenticado es su dueño, también para recursos referenciados por `inventoryItemId`.
7. **Autenticación y registro:** mantener el flujo simple de email y contraseña. No requerir confirmación de email y no integrar JavaMailSender ni otra dependencia de correo durante la migración.
8. **SDD como puerta de entrada:** cada módulo del monolito tendrá su propia spec. No se inicia la migración de un módulo hasta que su spec sea suficientemente clara, no tenga dudas bloqueantes y haya sido revisada con el usuario.

9. **Envoltura HTTP común:** Todas las respuestas HTTP del monolito, exitosas o de error, usan `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`. `data` contiene el payload funcional o `null` si no hay payload; `message.type` clasifica el resultado y `message.text` contiene el mensaje del backend. Es obligatorio para Auth y todos los módulos actuales y futuros. Los códigos HTTP siguen indicando el resultado de la operación.

## Criterios transversales

- Preservar reglas de negocio y datos existentes salvo cambios expresamente acordados.
- Hacer visibles las diferencias entre documentación, comportamiento del código actual y diseño propuesto.
- No asumir que los documentos del repositorio describen perfectamente la implementación: contrastarlos con el código antes de cerrar cada spec.
- Tratar las mejoras que cambien el contrato como propuestas para revisar en la spec, no como cambios implícitos.
- Definir criterios de aceptación observables por módulo, incluyendo HTTP, autorización, persistencia y dependencias entre módulos cuando correspondan.

## Orden propuesto de migración

Auth ya fue migrado y es la base de autenticación. Para los módulos restantes, el orden recomendado por dependencias es:

1. **Class**: catálogo y cálculo independiente; Player necesita validar `classId` y Combat necesita stats.
2. **Player**: depende de Auth y Class; debe terminar la creación, ownership y estado vivo/muerto antes de Inventory/Tower/Combat.
3. **Inventory**: depende de Player para ownership y nivel de equipamiento; carga IDs que World y Loot referencian.
4. **World**: depende de Inventory para validar los `itemId` de productos NPC; expone mapas/enemigos/NPCs a Tower/Loot/Combat.
5. **Tower** y **Loot**: ambos pueden migrarse después de Player/World/Inventory; Tower usa Player/World y Loot usa World/Inventory.
6. **Combat**: último, porque integra Player, Class, World, Inventory y Loot en un único flujo transaccional/idempotente.

Orden de bootstrap de catálogos: Class → Items de Inventory → World → Tower → Loot. Los inicializadores usan `@Order` para que las referencias de módulos dependientes se validen después de cargar sus catálogos fuente. Las filas se insertan únicamente si faltan; no se actualizan ni borran datos existentes.

## Estado

Estas decisiones son la base acordada del plan. Los detalles técnicos todavía no especificados se resolverán módulo por módulo mediante SDD antes de implementar.
