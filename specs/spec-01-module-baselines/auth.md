# Spec de módulo: Auth

**Estado:** Aprobada por el usuario; implementación en el monolito completada  
**Módulo:** Auth  
**Base global:** `PROJECT_DECISIONS.md`

> **Vigencia:** Esta spec conserva el diseño aprobado y la evidencia usada para implementar Auth en el monolito. Las rutas `gateway/` y `microservices/` son referencias históricas al sistema de origen y no están presentes en esta rama.

## 1. Objetivo y límites

Gestionar registro y autenticación con email y contraseña, almacenar contraseñas con BCrypt, emitir JWT de acceso y proporcionar la identidad autenticada al resto del monolito.

Incluye registro, login, validación de credenciales, emisión y verificación de JWT, cookie de autenticación y estado de cuenta que afecta al acceso. Excluye verificación de email, envío de correos, JavaMailSender y otras integraciones de email. No incluye autorización de ownership de los módulos de juego, aunque provee la identidad que estos usarán.

## 2. Evidencia del sistema actual

- Gateway: `gateway/src/auth/auth.controller.ts`, `auth.middleware.ts`, DTOs y `gateway/README.md`.
- Auth Java: `microservices/auth/src/main/java/com/chocolatada/auth/`.
- Persistencia: `microservices/auth/sql/init.sql`; entidad `UserEntity`, tabla `users` en esquema `auth`.
- JWT: `JwtTokenProvider` usa HMAC256 y claims `userId`, `email`, `type=login`; vencimiento actual de 24 horas.
- Password: BCrypt mediante `PasswordEncoderService`; `UserValidator` requiere email válido y contraseña alfanumérica de al menos 6 caracteres.
- El servicio de origen registraba usuarios como `PENDING`, impedía login a `PENDING` y `BANNED`, y exponía verificación de email. Decisión adoptada para el monolito: todo registro nuevo queda `ACTIVE`; no hay verificación de email. El login exige `ACTIVE` y rechaza `PENDING` y `BANNED`.
- Login HTTP actual es `POST /auth/login`, responde 200 con `message` y `jwt`, y además establece la cookie `auth_jwt`. Registro es `POST /auth/register`, responde 201 con `message`.
- Hay divergencia documental/configuración sobre atributos de cookie: el código del gateway fija `secure=true`, `sameSite=none`; el README habla de `sameSite=lax` y `secure` en producción. Decisión: `HttpOnly`; `Secure` en producción/HTTPS; `SameSite=None` cuando frontend y API sean cross-site; duración alineada al JWT de 24 horas.

## 3. Requisitos funcionales

- **AUTH-001:** Registrar una cuenta usando email y contraseña, rechazando emails duplicados y guardando cada cuenta nueva con estado `ACTIVE`.
- **AUTH-002:** Guardar la contraseña usando BCrypt, nunca en texto plano.
- **AUTH-003:** Validar email y exigir al registrar una contraseña de 12 a 128 caracteres. Se permiten frases y símbolos sin exigir combinaciones rígidas de categorías; se rechazan contraseñas comunes. Login comprueba la contraseña recibida contra el hash, sin aplicar reglas nuevas que impidan acceder a cuentas existentes.
- **AUTH-004:** Autenticar por email y contraseña solo si el estado es `ACTIVE`; rechazar cuentas `PENDING` o `BANNED`. Credenciales inválidas producen 401 sin revelar si falló email o contraseña.
- **AUTH-005:** Emitir JWT con `userId`, `email`, tipo de token de acceso y expiración; los módulos protegidos podrán validar el token.
- **AUTH-006:** Login establece cookie `auth_jwt` con `HttpOnly`, devuelve también el JWT en JSON y alinea la expiración de cookie con el JWT (24 horas inicialmente). `Secure` se activa en producción/HTTPS; `SameSite=None` si frontend y API son cross-site.
- **AUTH-007:** Rutas públicas de Auth no requieren JWT; las rutas del juego sí.
- **AUTH-008:** No enviar correos ni requerir confirmación de email.
- **AUTH-009:** No registrar contraseñas ni JWTs en logs.
- **AUTH-010:** Aplicar rate limiting por IP: 5 intentos fallidos de login cada 15 minutos y 5 solicitudes de registro por hora; responder 429 sin bloqueo permanente de cuenta.

## 4. API HTTP propuesta

> **Contrato HTTP objetivo global:** Toda respuesta exitosa o de error usa `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`. `data` contiene el payload funcional o `null` si no hay payload. En las tablas de evidencia, las estructuras heredadas representan el payload funcional que irá dentro de `data`.
Inicialmente se preserva el contrato actual:

| ID | Método/ruta | Auth | Request | Response | Errores |
|---|---|---|---|---|---|
| AUTH-API-01 | `POST /auth/register` | Pública | `{ "email": string, "password": string }` | 201: `{ "data": null, "message": { "type": "success", "text": "..." } }` | 400 inválido; 409 email duplicado; 429 rate limit; 500 inesperado, todos con envoltura global |
| AUTH-API-02 | `POST /auth/login` | Pública | `{ "email": string, "password": string }` | 200: `{ "data": { "jwt": string }, "message": { "type": "success", "text": "..." } }`; establece `auth_jwt` | 400 inválido; 401 credenciales inválidas/no habilitadas; 429 rate limit; 500 inesperado, todos con envoltura global |

No se incluye endpoint de verificación de email. Cualquier mejora del contrato se deja como propuesta explícita y se evalúa por su impacto en compatibilidad.

## 5. Seguridad

- Validar firma, expiración, tipo de token y claims requeridos en cada solicitud autenticada.
- Cookie: `HttpOnly`; `Secure` en producción/HTTPS; `SameSite=None` cuando frontend y API sean cross-site (valor configurable; default `Lax`); expiración igual al JWT (24 horas). Dominio y path usan valores por defecto salvo necesidad del despliegue.
- Mantener el mismo secreto HMAC configurable para conservar la validez de JWT vigentes; no incluirlo en el repositorio. Aceptar JWTs existentes con claims `userId`, `email`, `type=login` y expiración de 24 horas hasta su vencimiento.
- Errores de login no deben permitir enumerar cuentas.
- Aplicar rate limiting en memoria por IP en una sola instancia inicial: login limita 5 intentos fallidos por ventana de 15 minutos y registro limita 5 solicitudes por ventana de una hora; responder 429. No bloquear cuentas permanentemente. Si el despliegue escala a múltiples instancias, estos límites no son globales y se debe revisar el diseño antes de hacerlo.
- Auth entrega el `userId` autenticado. Cada módulo dueño de recursos aplica la comprobación de ownership acordada globalmente.

## 6. Persistencia y datos

Preservar tabla, esquema, datos e IDs existentes: `auth.users(id, email, password, status, created_at)`, email único, status enum `PENDING|ACTIVE|BANNED`. No se requiere cambio de esquema. Se deben conservar IDs existentes para que referencias `user_id` en `player` sigan siendo válidas.

## 7. Dependencias entre módulos

Auth no depende de módulos de juego. Los módulos protegidos consumen la identidad validada por la seguridad HTTP del monolito; las comprobaciones de ownership se realizan en sus propias operaciones de aplicación.

## 8. Aceptación preliminar

- Registro exitoso persiste email único, estado `ACTIVE` y contraseña hasheada. Rechaza contraseña común del blocklist y acepta símbolos/frases dentro del rango de longitud.
- Email duplicado devuelve conflicto sin modificar la cuenta existente.
- Login con cuenta `ACTIVE` establece cookie JWT válida y retorna JWT en JSON; login con `PENDING` o `BANNED` se rechaza. Hashes legacy BCrypt sin prefijo siguen verificándose. Passwords de más de 72 bytes quedan verificables con el formato nuevo.
- Contraseña incorrecta y email inexistente devuelven el mismo error externo 401.
- JWT ausente, inválido o expirado en ruta protegida devuelve 401; JWT legados correctamente firmados siguen siendo aceptados hasta expirar.
- Rutas de registro y login son públicas; ruta protegida no lo es.
- Ningún log contiene contraseña ni token. SameSite default `Lax`, con configuración `None` para despliegues cross-site y Secure obligatorio allí. Los límites de rate control devuelven 429 con los umbrales especificados; X-Forwarded-For solo se acepta tras proxies confiables.
- Las cuentas existentes conservan IDs y relaciones; no se alteran datos existentes.

## 9. Decisiones confirmadas y precisión de implementación

- Registro nuevo siempre guarda estado `ACTIVE`; login solo acepta `ACTIVE` y rechaza `PENDING`/`BANNED`. No hay verificación de email.
- Password: 12–128 caracteres; se permiten frases y símbolos sin exigir categorías rígidas; rechazar contraseñas presentes en un blocklist local versionado dentro del proyecto, sin servicio externo; almacenar con BCrypt. Para soportar hasta 128 caracteres sin la limitación de BCrypt (~72 bytes), las nuevas contraseñas usan SHA-256 sobre UTF-8 seguido de BCrypt y el prefijo `{bcrypt-sha256-v1}`. Los hashes existentes sin prefijo se verifican como BCrypt legacy. El login reconoce ese formato y verifica hashes BCrypt legados sin prefijo directamente, sin migrar filas.
- Login devuelve JWT en el JSON y también establece `auth_jwt`.
- Cookie: `HttpOnly`; `Secure` en producción/HTTPS; `SameSite=None` si frontend y API son cross-site (default `Lax`); expiración igual al JWT de 24 horas.
- Rate limit con ventanas móviles en memoria por IP para la primera etapa de una sola instancia, con un máximo de 10.000 IPs rastreadas por limitador: login 5 intentos fallidos cada 15 minutos; registro 5 solicitudes por hora; devolver 429, sin bloqueo permanente de cuenta. Confiar en `X-Forwarded-For` solo desde proxies explícitamente configurados como confiables; en otro caso usar la IP de conexión.

### Sin decisiones funcionales pendientes

Todas las decisiones de esta spec fueron aclaradas y aprobadas por el usuario antes de implementar Auth en el monolito. Esa implementación está completa.

## 10. Revisión SDD

- [x] Código y documentación actual de Auth inspeccionados.
- [x] Política cuantificable de contraseña y umbrales de rate limiting confirmados por el usuario.
- [x] Contrato y política de cookie confirmados por el usuario.
- [x] Criterios de aceptación detallados para contraseñas comunes, longitud BCrypt, JWT legado, cookie y respuestas 429.
- [x] Usuario aprobó la spec antes de implementar Auth en el monolito.











