# Spec de módulo o cambio: <nombre>

**Estado:** Borrador | En revisión | Aprobada para implementación
**Módulo:** <Auth / Player / Class / Inventory / Combat / Loot / Tower / World>
**Fecha de actualización:** <AAAA-MM-DD>

## 1. Objetivo y límites

- Problema que resuelve:
- Responsabilidades incluidas:
- Responsabilidades excluidas:
- Comportamiento actual relacionado:

## 2. Evidencia del sistema actual

Registrar rutas HTTP, controladores/servicios/repositorios Java, entidades, SQL y configuración revisados. Señalar contradicciones entre decisiones, specs y código del monolito.

| Área | Evidencia / ubicación | Observaciones |
|---|---|---|
| HTTP actual | | |
| Lógica de negocio | | |
| Persistencia | | |
| Integraciones | | |

## 3. Requisitos funcionales

Enumerar comportamientos con identificadores estables (`REQ-001`, etc.). Incluir flujos correctos, errores de dominio y reglas de negocio.

## 4. API HTTP propuesta

Documentar método, ruta, autenticación, request, response y errores. Indicar si se conserva o modifica el contrato actual y por qué.

| ID | Método y ruta | Auth | Request/Response | Errores | Compatibilidad |
|---|---|---|---|---|---|
| | | | | | |

## 5. Seguridad y ownership

- Rutas públicas y autenticadas:
- Datos del JWT requeridos:
- Recursos de jugador y verificación de propiedad:
- Resolución de ownership para IDs indirectos (por ejemplo, `inventoryItemId`):
- Validación de entrada, límites y tratamiento de errores:

## 6. Persistencia y datos

- Tablas/esquemas actuales que se preservan:
- Entidades y relaciones:
- Restricciones e índices relevantes:
- Transacciones y concurrencia:
- Cambios mínimos de esquema, si son imprescindibles:
- Política de preservación de datos:

## 7. Dependencias entre módulos

Describir qué operaciones requiere de otros módulos y la dirección de las dependencias. Evitar dependencias circulares; explicar cómo se coordinan operaciones que cruzan módulos.

| Módulo proveedor | Operación requerida | Motivo | Consistencia/transacción |
|---|---|---|---|
| | | | |

## 8. Requisitos no funcionales

- Rendimiento/carga esperada, si se conoce:
- Idempotencia y concurrencia:
- Logging y datos que no deben registrarse:
- Configuración y secretos:
- Docker/despliegue/health checks:

## 9. Criterios de aceptación

Definir resultados verificables por requisito. Incluir casos de autorización, errores HTTP, persistencia y flujos integrados pertinentes.

- [ ] 

## 10. Plan de implementación

Pasos pequeños y revisables para implementar el cambio en el monolito, con dependencias y puntos de verificación.

## 11. Preguntas y decisiones pendientes

No marcar la spec como aprobada mientras quede una pregunta que pueda cambiar el comportamiento, el modelo de datos, la seguridad o la integración.

| Pregunta | Impacto | Responsable | Respuesta/decisión |
|---|---|---|---|
| | | | |

## 12. Revisión SDD

- [ ] Contraste con documentación y código actual completado.
- [ ] No quedan dudas bloqueantes.
- [ ] Contrato HTTP y cambios propuestos están explícitos.
- [ ] Persistencia respeta las decisiones globales.
- [ ] Ownership y seguridad están especificados.
- [ ] Criterios de aceptación son verificables.
- [ ] Usuario revisó y aprobó la spec para implementación.
