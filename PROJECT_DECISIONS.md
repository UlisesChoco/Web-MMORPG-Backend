# Project decisions: Web MMORPG

## Current state

The migration from the NestJS gateway and Java microservices to the Java modular monolith is complete. The maintained backend is the Java 17 / Spring Boot application in `monolith/Web-MMORPG`, with the Auth, Class, Player, Inventory, World, Tower, Loot and Combat modules.

The specs under `specs/spec-01-module-baselines/` preserve the approved requirements and evidence used to build the current modules. References there to the former gateway or microservices describe historical source behavior; those projects are not part of this branch. New work should use a focused, current spec rather than treating an old implementation plan as pending work.

## Active engineering decisions

1. **Language and framework:** use Java 17 and the existing Spring Boot application. Agree on any runtime or framework version change before implementing it.
2. **Module boundaries:** keep the eight domain modules explicit. HTTP is the external interface; modules call one another through narrow in-process Java services.
3. **Persistence:** preserve the existing MySQL schemas, tables, IDs and data unless an approved spec explicitly changes them. Do not let Hibernate create or alter application schemas.
4. **HTTP contract:** all successful and handled-error responses use `{ "data": ..., "message": { "type": "success|info|error", "text": "..." } }`. `data` is the functional payload or `null`; HTTP status codes retain their operational meaning. Auth still has a documented response-contract discrepancy; its focused correction spec in `specs/spec-02-auth-http-contract/` is pending user approval.
5. **Authorization:** every operation on player-owned data checks the authenticated owner, including ownership reached through indirect identifiers such as `inventoryItemId`.
6. **Authentication:** retain email/password authentication and the current JWT-cookie flow. Email verification and mail integrations are outside the current product scope.
7. **Infrastructure:** local Docker Compose is for this project only. Preserve persistent MySQL data; destructive reset or volume removal requires explicit user authorization.
8. **Dependencies:** module communication remains in-process. Do not add gRPC, Kafka, brokers or email dependencies without a separately approved project decision.
9. **Catalog initialization:** keep the existing dependency order: Class, Inventory items, World, Tower, then Loot. Catalog loaders insert missing IDs only and do not overwrite or delete existing rows.

## Change workflow

Use the module baseline and relevant focused specs as evidence. Treat current source code as runtime evidence and report discrepancies instead of silently choosing between code and documentation. Discuss requirements with the user until material questions are resolved, then use `spec_writer` to draft or update a focused spec with observable acceptance criteria. If the spec writer reports no blocking questions, the parent agent may launch `implementer`; otherwise return to the discussion. `verifier` reviews the code and routes findings back to `implementer` until it conforms. Verifier acceptance does not close a spec: only the user can explicitly close it. Agents must not approve or close specs on the user's behalf.
