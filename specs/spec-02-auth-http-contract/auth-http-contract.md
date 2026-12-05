# Spec de corrección: contrato HTTP de Auth

**Estado:** Cerrada por el usuario el 2026-12-05
**Módulo:** Auth  
**Fecha:** 2026-12-04  
**Spec base:** [`spec-01-module-baselines/auth.md`](../spec-01-module-baselines/auth.md)
**Decisión global:** [`PROJECT_DECISIONS.md`](../../PROJECT_DECISIONS.md)

## 1. Objetivo y límites

Alinear las respuestas HTTP de Auth con el sobre global que ya usan los otros siete módulos del monolito:

```json
{
  "data": null,
  "message": { "type": "success|info|error", "text": "..." }
}
```

El cambio cubre únicamente la serialización JSON de las solicitudes existentes `POST /auth/register` y `POST /auth/login`, incluidos los errores que se producen al procesarlas: validación, errores de dominio/credenciales, email duplicado, rate limit y excepciones inesperadas. Conserva rutas, códigos HTTP, validación, autenticación, lógica de registro/login, rate limiting, textos externos y atributos/duración de la cookie. No cambia los contratos de los otros módulos.

Quedan fuera los `404` de rutas inexistentes y los `405` de métodos no admitidos; esta spec no define ni modifica esas respuestas.

Esta spec complementa la spec aprobada de Auth y concreta su requisito de envoltura global; en caso de discrepancia, este documento gobierna solo el contrato HTTP de Auth.

## 2. Evidencia del sistema actual

| Área | Evidencia | Comportamiento observado |
|---|---|---|
| Registro | `AuthController.register` | HTTP 201 con `MessageResponse`, serializado como `{ "message": "..." }`. |
| Login | `AuthController.login` | HTTP 200 con `LoginResponse`, serializado como `{ "message": "...", "jwt": "..." }`; también establece `Set-Cookie: auth_jwt`. |
| Errores procesando Auth | `auth/api/ApiExceptionHandler.java`, `ApiExceptionHandler` | `AuthException`, validación y excepciones inesperadas se serializan como `{ "code": ..., "details": "..." }`. El advice tiene `@RestControllerAdvice` sin limitar el alcance a Auth. |
| Rate limit | `InMemoryRateLimiter` | Lanza `AuthException` con HTTP 429; el advice actual lo convierte al formato `{code, details}`. |
| Contrato compartido | `shared/api/ApiResponse.java` | Define `data` y `message(type,text)`, con helpers para éxito y error. |
| Otras rutas protegidas | `JwtAuthenticationFilter.unauthorized` | El 401 ya responde `{ "data": null, "message": { "type": "error", "text": "No autorizado" } }`. |
| Errores de otros módulos | `*/*ExceptionHandler.java` | Los handlers de los otros siete módulos están limitados a sus controladores mediante `assignableTypes` y tienen `@Order(Ordered.HIGHEST_PRECEDENCE)`. La corrección debe conservar ese aislamiento y no cambiar sus respuestas. |
| Decisiones | `PROJECT_DECISIONS.md`, decisión 4 | Exige el sobre para todas las respuestas HTTP, exitosas o de error, de Auth y de todos los módulos. |

## 3. Requisitos funcionales

- **AUTH-HTTP-001:** El registro exitoso responde HTTP 201 con `data: null` y `message.type: "success"`; el texto conserva el mensaje de éxito actual.
- **AUTH-HTTP-002:** El login exitoso responde HTTP 200 con el JWT dentro de `data.jwt` y `message.type: "success"`; conserva el texto actual `Login exitoso`.
- **AUTH-HTTP-003:** El login mantiene la cookie `auth_jwt` en `Set-Cookie`, con sus atributos y expiración actuales. La cookie es independiente del cuerpo JSON.
- **AUTH-HTTP-004:** Todos los errores manejados por Auth usan `data: null` y `message.type: "error"`, con el texto externo que corresponda; no exponen `code` ni `details` como campos de nivel raíz.
- **AUTH-HTTP-005:** Los errores conservan su código HTTP actual: validación/entrada inválida 400, credenciales inválidas 401, email duplicado 409, rate limit 429 y errores inesperados 500.
- **AUTH-HTTP-006:** El formato del JWT, credenciales y reglas de contraseña, estado de cuenta, rate limiting y flujo de cookie no cambian como parte de esta corrección.
- **AUTH-HTTP-007:** El cambio de manejo de errores queda acotado a `POST /auth/register` y `POST /auth/login`; no modifica contratos ni respuestas de controladores de otros módulos. Los errores 404 por rutas no definidas y 405 por métodos no admitidos quedan fuera del alcance.

## 4. API HTTP objetivo

| ID | Método y ruta | Auth | Request | Respuesta objetivo | Errores |
|---|---|---|---|---|---|
| AUTH-HTTP-API-01 | `POST /auth/register` | Pública | `{ "email": string, "password": string }` | 201: `{ "data": null, "message": { "type": "success", "text": "Usuario registrado exitosamente" } }` | 400, 409, 429 y 500; todos con `data:null` y `message.type:"error"`. |
| AUTH-HTTP-API-02 | `POST /auth/login` | Pública | `{ "email": string, "password": string }` | 200: `{ "data": { "jwt": string }, "message": { "type": "success", "text": "Login exitoso" } }`; además establece `auth_jwt`. | 400, 401, 429 y 500; todos con `data:null` y `message.type:"error"`. |

Para errores de dominio se conserva el texto actual de `AuthException` (por ejemplo, credenciales inválidas, email duplicado o rate limit). Los errores de validación de DTO/JSON mantienen el texto genérico `La solicitud tiene datos inválidos`; los errores inesperados mantienen `Error interno del servidor`. Los estados HTTP siguen siendo la fuente para distinguir el resultado operacional.

## 5. Seguridad y alcance

- Registro y login siguen siendo públicos.
- No incluir secretos ni credenciales en respuestas o logs.
- El JWT continúa presente en `data.jwt` como ya establece la spec base y también en la cookie `auth_jwt`.
- El rechazo JWT de rutas protegidas ya usa la envoltura global y queda fuera del cambio, salvo como comportamiento que debe preservarse. También quedan fuera los errores 404/405 de rutas o métodos no definidos.
- El advice de Auth debe quedar aislado de los controladores de otros módulos para que el cambio de serialización no altere sus respuestas.
- No modificar cookie, CORS, autenticación, ownership ni rate limiting.

## 6. Persistencia y dependencias

No se modifican tablas, datos, entidades, transacciones ni IDs. No se agregan dependencias. El módulo continúa usando `shared.api.ApiResponse` como contrato común.

## 7. Criterios de aceptación

- [ ] Registro exitoso devuelve HTTP 201 y exactamente las claves raíz `data` y `message`, con `data:null`.
- [ ] Login exitoso devuelve HTTP 200 y exactamente las claves raíz `data` y `message`; `data.jwt` contiene el token y se conserva la cookie `auth_jwt`.
- [ ] Email duplicado devuelve HTTP 409 con el sobre común y sin cambiar la cuenta existente.
- [ ] Credenciales inválidas devuelven HTTP 401 con el sobre común y sin revelar si falló email o contraseña.
- [ ] Entrada inválida devuelve HTTP 400 con el sobre común.
- [ ] Un cuerpo JSON malformado devuelve HTTP 400 con el sobre común y el texto genérico actual.
- [ ] Rate limiting devuelve HTTP 429 con el sobre común.
- [ ] Error inesperado devuelve HTTP 500 con el sobre común y mensaje externo genérico.
- [ ] Los módulos distintos de Auth conservan sus contratos; el 401 del filtro JWT conserva el sobre actual.

## 8. Plan de implementación propuesta

1. Cambiar los DTOs/cuerpos de éxito de registro y login para responder con `ApiResponse`.
2. Cambiar `ApiExceptionHandler` para producir `ApiResponse.error(...)` en los errores de dominio, validación e inesperados.
3. Verificar los criterios de aceptación con requests HTTP de éxito y error, incluida la conservación del `Set-Cookie`.

## 9. Preguntas y decisiones pendientes

No quedan preguntas funcionales bloqueantes según el alcance acordado: la spec cubre las dos solicitudes Auth existentes y sus errores al procesarlas; excluye 404/405, conserva los estados/textos/payloads/cookie actuales y exige que los demás módulos no cambien su contrato. El validador no encontró discrepancias en su revisión estática. Bruno MCP confirmó el sobre común en el error 409 de registro duplicado, el login 200 con JWT/cookie y una respuesta exitosa de World. No se ejercitaron todos los criterios de aceptación dinámicamente. El usuario cerró explícitamente esta spec el 2026-12-05.

## 10. Revisión SDD

- [x] Código actual y contrato compartido inspeccionados.
- [x] Alcance limitado a `POST /auth/register`, `POST /auth/login` y errores producidos al procesarlos; 404/405 excluidos.
- [x] Códigos HTTP, cookie y lógica existente que deben preservarse están explícitos.
- [x] Criterios de aceptación observables definidos.
- [x] Aislamiento del advice de Auth y compatibilidad de los otros módulos explícitos.
- [x] El validador independiente no encontró discrepancias en la revisión estática del código.
- [ ] Todos los criterios de aceptación verificados con llamadas HTTP o pruebas.
- [x] Usuario cerró explícitamente la spec el 2026-12-05.
