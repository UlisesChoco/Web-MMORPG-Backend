# Web MMORPG modular monolith

Java 17 / Spring Boot modular monolith with Auth, Class, Player, Inventory, World, Tower, Loot, and Combat implemented. World catalogs, Tower enemy associations, and Loot drop tables remain empty where no canonical source values were present. Catalog data is loaded insert-only from separate YAML files. The original gateway and microservices remain in the repository as migration references.

## Auth configuration

The application connects to the existing MySQL `auth` schema and validates the existing schema; it does not create tables or migrate data.

Required environment values:

- `JWT_SECRET`: same HMAC secret used by the existing Auth service, so already-issued login JWTs remain valid until expiry.
- `AUTH_DB_URL`: JDBC URL for the existing `auth` database (for example, `jdbc:mysql://localhost:3306/auth`).
- `AUTH_DB_USERNAME` and `AUTH_DB_PASSWORD`: database credentials.

Optional values:

- `PORT` (default `8080`)
- `AUTH_COOKIE_SAME_SITE` (`Lax` by default; use `None` when the frontend and API are cross-site)
- `AUTH_COOKIE_SECURE` (`true` for production/HTTPS; SameSite=None always enforces Secure)
- `AUTH_COOKIE_DOMAIN` and `AUTH_COOKIE_PATH`
- `AUTH_TRUSTED_PROXIES`: comma-separated numeric IPv4/IPv6 literals or CIDRs (for example, `10.0.0.0/8,2001:db8::/32`). Hostnames, ports, and IPv6 zone IDs are rejected; bracketed IPv6 literals are accepted. Only these peers may supply a trusted `X-Forwarded-For` chain; every forwarded hop must also be a numeric IP literal.
- `CORS_ALLOWED_ORIGINS`: comma-separated browser origins; defaults match the existing gateway configuration.

Run locally from this directory with `./gradlew bootRun` (Windows: `gradlew.bat bootRun`). The first release uses in-memory rate-limit state and must run as one application instance for limits to be global. Each limiter tracks at most 10,000 distinct IPs; when full, requests from new IPs receive 429 until expired windows are pruned, while tracked IPs continue under their normal limits.

Routes:

- POST /auth/register
- POST /auth/login
- GET /player-class
- GET /player-class/{id}
- GET /player-class-modifiers/{id}
- GET /player-class/scaled-stats/{id}
- POST /players
- GET /players/me
- GET /players/ranking
- GET /players/{playerId}
- PATCH /players/{playerId}
- POST /players/{playerId}/stat-allocations
- GET /players/{playerId}/inventory
- GET /players/{playerId}/inventory/equipped-items
- POST /players/{playerId}/inventory/items
- DELETE /players/{playerId}/inventory/items/{inventoryItemId}
- PUT /players/{playerId}/inventory/items/{inventoryItemId}/equipment
- DELETE /players/{playerId}/inventory/items/{inventoryItemId}/equipment
- GET /players/{playerId}/inventory/equipment-bonuses
- GET /items?requiredLevel={n}&onlyHigherThan={bool}&slot={slot}
- GET /map
- GET /map/{id}
- GET /map/enemies/{id}
- GET /map/enemies-expanded/{id}
- GET /enemy/{id}
- GET /npc
- GET /npc/{id}
- GET /npc-item/{npcId}
- GET /towers
- GET /towers/floors/{floor}
- GET /towers/floors/{floor}/enemies
- GET /players/{playerId}/tower-progress
- PUT /players/{playerId}/tower-progress
- GET /loot/drop-table/{enemyId}
- POST /combat/process
- GET /combat-history/by-player/{playerId}
- GET /combat-history/win-count/{playerId}
- GET /combat-history/recent
- GET /fatal-combat-replay/{combatId}
- GET /fatal-combat-replay/recent-fatalities

The login route returns the JWT JSON response and sets the `auth_jwt` HTTP-only cookie. Auth, Class, Player, Inventory, and Tower routes require a valid `auth_jwt` cookie. World GET routes are public and read-only. Tower progress is monotonic: updating with a lower floor preserves the maximum already reached. Tower's floor and progress uniqueness indexes are installed after startup duplicate checks; duplicate rows stop startup for manual resolution.

Loot's drop-table route also requires a valid `auth_jwt` cookie. The Loot YAML is currently empty because the legacy probabilities exceed 1 and reference items/enemies without canonical catalog rows. Loot allows nullable `item_id` for the explicit no-drop row; the startup initializer applies this schema change without changing existing item IDs or values.

Combat processing and per-player history/win-count routes require a valid `auth_jwt` cookie and verify player ownership. `POST /combat/process` also requires an `Idempotency-Key` UUID header. Combat history recent, fatal replay, and recent fatalities are public. Combat effects, rewards, history, fatal replay, and the stored idempotency response commit in one transaction. The `combat_idempotency` table is created by the application initializer for existing volumes and is also included in the Combat SQL initialization script. Since World and Loot catalog data are empty, enemy requests currently return 404 until canonical data is supplied; a winning combat with no Loot table also returns 404 and rolls back the entire operation.

Combat rewards stop granting experience once the player is at level 50. In that case, `loot.experience` in the combat response reports the effective reward (`0`), while gold remains eligible for its normal maximum-value validation.

Fatal combats return a zeroed `loot` object (`gold: 0`, `experience: 0`, `itemId: null`) to preserve the Combat result DTO without granting rewards.




