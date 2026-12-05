# Web MMORPG Modular Monolith

The migration to this modular monolith is complete. This is the maintained backend application.

Java 17 / Spring Boot application with Auth, Class, Player, Inventory, World, Tower, Loot and Combat modules. The modules expose HTTP endpoints and use internal Java service calls. Catalog entries are loaded from module-owned YAML resources using insert-only initialization; sample catalog contents may not represent complete production game content.

## Database and configuration

The application maps the existing MySQL schemas and validates their tables; Hibernate does not create or alter application schemas. The root Docker Compose setup initializes a new local MySQL volume from the schema definitions stored with the monolith and then starts the API.

Copy the root `.env.example` to `.env` and set local values before using Compose. Required application values:

- `JWT_SECRET`: HMAC signing secret; keep it consistent with tokens that must remain valid.
- `AUTH_DB_URL`: JDBC URL for the existing `auth` schema, for example `jdbc:mysql://localhost:3306/auth`.
- `AUTH_DB_USERNAME` and `AUTH_DB_PASSWORD`: database credentials.

Optional values include `PORT` (default `8080`), `AUTH_COOKIE_SAME_SITE` (default `Lax`), `AUTH_COOKIE_SECURE`, `AUTH_COOKIE_DOMAIN`, `AUTH_COOKIE_PATH`, `AUTH_TRUSTED_PROXIES`, and `CORS_ALLOWED_ORIGINS`.

For local execution from this directory, run `gradlew.bat bootRun` on Windows or `./gradlew bootRun` on Unix-like systems. The in-memory rate limiters are intended for a single application instance; multi-instance deployments need shared rate-limit state.

## API routes

- Auth: `POST /auth/register`, `POST /auth/login`
- Class: `GET /player-class`, `GET /player-class/{id}`, `GET /player-class-modifiers/{id}`, `GET /player-class/scaled-stats/{id}`
- Player: `POST /players`, `GET /players/me`, `GET /players/ranking`, `GET /players/{playerId}`, `PATCH /players/{playerId}`, `POST /players/{playerId}/stat-allocations`
- Inventory: `GET /players/{playerId}/inventory`, `GET /players/{playerId}/inventory/equipped-items`, `POST /players/{playerId}/inventory/items`, `DELETE /players/{playerId}/inventory/items/{inventoryItemId}`, `PUT /players/{playerId}/inventory/items/{inventoryItemId}/equipment`, `DELETE /players/{playerId}/inventory/items/{inventoryItemId}/equipment`, `GET /players/{playerId}/inventory/equipment-bonuses`, `GET /items`
- World: `GET /map`, `GET /map/{id}`, `GET /map/enemies/{id}`, `GET /map/enemies-expanded/{id}`, `GET /enemy/{id}`, `GET /npc`, `GET /npc/{id}`, `GET /npc-item/{npcId}`
- Tower: `GET /towers`, `GET /towers/floors/{floor}`, `GET /towers/floors/{floor}/enemies`, `GET /players/{playerId}/tower-progress`, `PUT /players/{playerId}/tower-progress`
- Loot: `GET /loot/drop-table/{enemyId}`
- Combat: `POST /combat/process`, `GET /combat-history/by-player/{playerId}`, `GET /combat-history/win-count/{playerId}`, `GET /combat-history/recent`, `GET /fatal-combat-replay/{combatId}`, `GET /fatal-combat-replay/recent-fatalities`

The game modules use the shared `{data, message}` envelope. Auth still returns its current module-specific response shape; aligning it with the shared envelope is described by a focused spec under the repository’s `specs/` directory and is pending user approval. Login returns a JWT and sets the HttpOnly `auth_jwt` cookie. Auth, Class, Player, Inventory, Tower, Loot and private Combat routes require that cookie; World reads and selected recent Combat/replay reads are public.

Combat processing requires an `Idempotency-Key` UUID. Its effects, rewards, history, fatal replay and idempotency response are committed atomically. Per-player history and win-count routes enforce ownership. Tower progress is monotonic and cannot be lowered.
