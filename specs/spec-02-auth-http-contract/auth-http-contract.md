# Spec de corrección: contrato HTTP de Auth

**Estado:** Lista para aprobación del usuario  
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

El cambio cubre únicamente la serialización JSON de `POST /auth/register`, `POST /auth/login` y sus errores manejados. Conserva rutas, códigos HTTP, validación, autenticación, lógica de registro/login, rate limiting y atributos/duración de la cookie. No cambia los contratos de los otros módulos.

Esta spec complementa la spec aprobada de Auth y concreta su requisito de envoltura global; en caso de discrepancia, este documento gobierna solo el contrato HTTP de Auth.

## 2. Evidencia del sistema actual

| Área | Evidencia | Comportamiento observado |
|---|---|---|
| Registro | `AuthController.register` | HTTP 201 con `MessageResponse`, serializado como `{ "message": "..." }`. |
| Login | `AuthController.login` | HTTP 200 con `LoginResponse`, serializado como `{ "message": "...", "jwt": "..." }`; también establece `Set-Cookie: auth_jwt`. |
| Errores de Auth | `ApiExceptionHandler` | Errores de dominio, validación y excepciones inesperadas se serializan como `{ "code": ..., "details": "..." }`. |
| Rate limit | `InMemoryRateLimiter` | Lanza `AuthException` con HTTP 429; el advice actual lo convierte al formato `{code, details}`. |
| Contrato compartido | `shared/api/ApiResponse.java` | Define `data` y `message(type,text)`, con helpers para éxito y error. |
| Otras rutas protegidas | `JwtAuthenticationFilter.unauthorized` | El 401 ya responde `{ "data": null, "message": { "type": "error", "text": "No autorizado" } }`. |
| Decisiones | `PROJECT_DECISIONS.md`, decisión 4 | Exige el sobre para todas las respuestas HTTP, exitosas o de error, de Auth y de todos los módulos. |

## 3. Requisitos funcionales

- **AUTH-HTTP-001:** El registro exitoso responde HTTP 201 con `data: null` y `message.type: "success"`; el texto conserva el mensaje de éxito actual.
- **AUTH-HTTP-002:** El login exitoso responde HTTP 200 con el JWT dentro de `data.jwt` y `message.type: "success"`; conserva el texto actual `Login exitoso`.
- **AUTH-HTTP-003:** El login mantiene la cookie `auth_jwt` en `Set-Cookie`, con sus atributos y expiración actuales. La cookie es independiente del cuerpo JSON.
- **AUTH-HTTP-004:** Todos los errores manejados por Auth usan `data: null` y `message.type: "error"`, con el texto externo que corresponda; no exponen `code` ni `details` como campos de nivel raíz.
- **AUTH-HTTP-005:** Los errores conservan su código HTTP actual: validación/entrada inválida 400, credenciales inválidas 401, email duplicado 409, rate limit 429 y errores inesperados 500.
- **AUTH-HTTP-006:** El formato del JWT, credenciales y reglas de contraseña, estado de cuenta, rate limiting y flujo de cookie no cambian como parte de esta corrección.

## 4. API HTTP objetivo

| ID | Método y ruta | Auth | Request | Respuesta objetivo | Errores |
|---|---|---|---|---|---|
| AUTH-HTTP-API-01 | `POST /auth/register` | Pública | `{ "email": string, "password": string }` | 201: `{ "data": null, "message": { "type": "success", "text": "Usuario registrado exitosamente" } }` | 400, 409, 429 y 500; todos con `data:null` y `message.type:"error"`. |
| AUTH-HTTP-API-02 | `POST /auth/login` | Pública | `{ "email": string, "password": string }` | 200: `{ "data": { "jwt": string }, "message": { "type": "success", "text": "Login exitoso" } }`; además establece `auth_jwt`. | 400, 401, 429 y 500; todos con `data:null` y `message.type:"error"`. |

Para errores de dominio se conserva el texto actual de `AuthException`. Los errores de validación mantienen el texto genérico `La solicitud tiene datos inválidos`; los errores inesperados mantienen `Error interno del servidor`. Los estados HTTP siguen siendo la fuente para distinguir el resultado operacional.

## 5. Seguridad y alcance

- Registro y login siguen siendo públicos.
- No incluir secretos ni credenciales en respuestas o logs.
- El JWT continúa presente en `data.jwt` como ya establece la spec base y también en la cookie `auth_jwt`.
- El rechazo JWT de rutas protegidas ya usa la envoltura global y queda fuera del cambio, salvo como comportamiento que debe preservarse.
- No modificar cookie, CORS, autenticación, ownership ni rate limiting.

## 6. Persistencia y dependencias

No se modifican tablas, datos, entidades, transacciones ni IDs. No se agregan dependencias. El módulo continúa usando `shared.api.ApiResponse` como contrato común.

## 7. Criterios de aceptación

- [ ] Registro exitoso devuelve HTTP 201 y exactamente las claves raíz `data` y `message`, con `data:null`.
- [ ] Login exitoso devuelve HTTP 200 y exactamente las claves raíz `data` y `message`; `data.jwt` contiene el token y se conserva la cookie `auth_jwt`.
- [ ] Email duplicado devuelve HTTP 409 con el sobre común y sin cambiar la cuenta existente.
- [ ] Credenciales inválidas devuelven HTTP 401 con el sobre común y sin revelar si falló email o contraseña.
- [ ] Entrada inválida devuelve HTTP 400 con el sobre común.
- [ ] Rate limiting devuelve HTTP 429 con el sobre común.
- [ ] Error inesperado devuelve HTTP 500 con el sobre común y mensaje externo genérico.
- [ ] Los módulos distintos de Auth y el 401 del filtro JWT no sufren cambios de contrato.

## 8. Plan de implementación propuesta

1. Cambiar los DTOs/cuerpos de éxito de registro y login para responder con `ApiResponse`.
2. Cambiar `ApiExceptionHandler` para producir `ApiResponse.error(...)` en los errores de dominio, validación e inesperados.
3. Verificar los criterios de aceptación con requests HTTP de éxito y error, incluida la conservación del `Set-Cookie`.

## 9. Preguntas y decisiones pendientes

No se identifican preguntas funcionales pendientes: el sobre objetivo y los payloads de Auth ya están definidos por la decisión global y la spec base aprobada. La aprobación del usuario para implementar esta corrección sigue pendiente.

## 10. Revisión SDD

- [x] Código actual y contrato compartido inspeccionados.
- [x] Alcance limitado a la serialización HTTP de Auth.
- [x] Códigos HTTP, cookie y lógica existente que deben preservarse están explícitos.
- [x] Criterios de aceptación observables definidos.
- [x] Auditoría independiente del spec completada; no encontró bloqueos ni preguntas materiales.
- [ ] Usuario revisó y aprobó la implementación.
