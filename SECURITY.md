# Security Rules — Web MMORPG Modular Monolith

## Authentication and cookies

- `POST /auth/register` and `POST /auth/login` are public. Protected routes require a valid JWT in the `auth_jwt` cookie.
- Validate JWT signature, expiration, access-token type and required identity claims.
- Set the authentication cookie as HttpOnly. Configure Secure for HTTPS deployments; SameSite defaults to Lax and must be None for cross-site frontend/API deployments, with Secure enabled.
- Keep JWT signing secrets outside tracked files. Use `.env.example` only for placeholders.
- Login and registration retain their configured IP rate limits. Do not log passwords or JWTs.

## Ownership and access

- Each operation on player-owned data must compare the authenticated user ID with the owner of the target player/resource.
- Resolve ownership through the stored owner relationship for indirect IDs such as inventory item IDs.
- World catalog reads and the documented public Combat history/replay routes are read-only and do not require a player session.
- Do not rely on caller-supplied player IDs as proof of ownership.

## Input, errors and responses

- Validate request DTOs, path IDs, query values and idempotency keys before applying state changes.
- Return the shared `{data, message}` envelope for successful game-module responses and handled errors. Auth response serialization is governed by its focused spec.
- Preserve meaningful HTTP statuses such as 400, 401, 403, 404, 409 and 429.
- Keep unexpected error details, SQL messages and stack traces out of client responses.

## Browser and proxy configuration

- Configure explicit allowed browser origins and credentialed CORS.
- The browser must send credentials for cookie-authenticated requests.
- Trust forwarded client IP headers only from explicitly configured trusted proxies. Otherwise use the connection peer address.
- Validate cookie domain, path and SameSite settings against the deployment topology.

## Data integrity

- Use transactions and database locks for operations that must be atomic or serialized, including equipment changes and combat rewards.
- Combat processing must be idempotent and commit history, rewards and replay state atomically.
- Catalog initialization must preserve existing IDs and rows. Never clear the local MySQL volume as a routine recovery step.
