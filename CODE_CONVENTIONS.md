# Code Conventions — Java Modular Monolith

## Java and module structure

- Use Java 17 and the Spring Boot configuration in `monolith/Web-MMORPG`.
- Keep packages under `com.chocolatada.webmmorpg.<module>`.
- Keep controllers, DTOs/views, application services, entities and repositories inside their owning module.
- Cross-module calls use narrow Java service interfaces. Do not add network calls between modules.
- Put only genuinely shared HTTP primitives in `shared`; avoid cross-module entity coupling.

## HTTP API

- Use Spring MVC controllers and typed request/view records.
- Validate request bodies with Jakarta Validation and validate path/query values before business operations.
- Every successful game-module response and handled error uses `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`.
- Preserve HTTP status semantics. Return `data: null` for responses without a payload.
- Do not expose stack traces, database errors, secrets or credentials in response bodies.
- Auth success/error serialization must follow its approved focused spec; preserve the JWT cookie behavior.

## Persistence and transactions

- Map the existing MySQL schemas and table structures. Keep Hibernate schema generation disabled; validate mappings instead.
- Use parameterized Spring Data queries and descriptive repository methods.
- Put transactions at application-service boundaries when an operation changes state.
- Use database locking for concurrent player/inventory/combat state changes as specified by the module spec.
- Do not migrate, delete or overwrite existing rows as part of catalog initialization.

## Catalog configuration

- Keep catalog input in module-owned YAML resources.
- Initialize catalogs in dependency order and insert only missing IDs.
- Validate references against their source module before inserting dependent catalog rows.
- Do not invent canonical game content when source data is unavailable.

## Configuration and delivery

- Read secrets from environment variables; keep real `.env` files out of Git.
- Keep the root Compose stack scoped to local monolith development and preserve its named MySQL volume.
- Keep changes narrow and reviewable, and do not claim checks passed unless they were run.
