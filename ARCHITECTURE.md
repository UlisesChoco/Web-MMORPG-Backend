# Web MMORPG Java Modular Monolith

The migration to this modular monolith is complete. This document describes the maintained backend architecture.

## Overview

The backend is one Java 17 / Spring Boot application. The browser calls its JSON REST API over HTTP; domain modules call each other through local Java services. The application runs on port `8080` by default and connects to the existing MySQL schemas while preserving their data.

```text
Browser / frontend
       │ HTTP + JSON, auth_jwt cookie
       ▼
Spring Boot application (:8080)
       ├── Auth
       ├── Class
       ├── Player
       ├── Inventory
       ├── World
       ├── Tower
       ├── Loot
       └── Combat
       │ local service calls / JPA
       ▼
MySQL schemas (existing structure and IDs)
```

## Modules

| Module | Responsibility | Main package |
|---|---|---|
| Auth | Registration, login, JWT and authenticated identity | `auth` |
| Class | Class catalog, modifiers and scaled stats | `playerclass` |
| Player | Character lifecycle, stats, ownership and ranking | `player` |
| Inventory | Item catalog, player inventory, equipment and bonuses | `inventory` |
| World | Read-only maps, enemies, NPCs and NPC products | `world` |
| Tower | Floors, floor enemies and monotonic player progress | `tower` |
| Loot | Enemy drop tables and internal reward rolls | `loot` |
| Combat | Combat simulation, history, fatal replays and rewards | `combat` |

Each module owns its HTTP controller, application/service logic, persistence mappings, and error handling. `shared.api.ApiResponse` defines the common HTTP envelope. Module dependencies are Java calls, not network calls; Combat coordinates Player, Class, Inventory, World and Loot within its transactional workflow.

## HTTP and authentication

Successful and error responses use:

```json
{
  "data": {},
  "message": { "type": "success|info|error", "text": "..." }
}
```

Auth exposes `POST /auth/register` and `POST /auth/login`. Login sets the HTTP-only `auth_jwt` cookie and also returns the JWT in its JSON payload. Protected routes validate the cookie and obtain the authenticated `userId`; each player-owned operation enforces ownership. World catalog reads and selected public Combat reads do not require authentication.

HTTP status codes carry the operation result: for example, invalid input uses 400, missing resources 404, ownership failures 403, conflicts 409 and rate limits 429. Auth still has a response-contract discrepancy documented in `specs/spec-02-auth-http-contract/`; that proposed change is pending user approval.

## Persistence and catalogs

The app uses the existing MySQL schemas and table IDs. Hibernate validates the mapped schema; it does not generate or alter application tables. Local Compose initialization provisions the same schemas from SQL scripts stored with the monolith. Existing database volumes and rows are preserved.

Catalog initializers load YAML in dependency order (Class, Inventory items, World, Tower, Loot). They insert missing IDs only and do not overwrite or delete existing rows. Catalog data without an agreed canonical source remains empty.

## Transactions and concurrency

Inventory equipment changes use transactional locking. Player creation and combat coordinate player state under database locks. Combat persists its result, rewards, history, fatal replay and idempotency record in one transaction. `POST /combat/process` requires an `Idempotency-Key` UUID.

## Local development

From the repository root, copy `.env.example` to `.env`, fill local secrets, then run:

```powershell
docker compose up --build -d
```

The Compose stack starts the project MySQL database and the monolith. The MySQL data volume is named `mysql_data`; do not remove it to reset the environment. See [the application README](monolith/Web-MMORPG/README.md) for required configuration and routes.

## Repository layout

- `.codex/`: project agent roles and configuration.
- `specs/`: module behavior baselines and approved or pending focused change specs.
- `monolith/Web-MMORPG/`: Java application, module packages, resources and database initialization.
- `docker/`: local MySQL setup support.
- `requests/`: HTTP request examples for the API.
