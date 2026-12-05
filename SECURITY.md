# Security Rules — Web-MMORPG-Backend

## 1. Authentication

- All routes except `/auth/*` require a valid JWT in the `auth_jwt` cookie.
- JWT must be verified against `JWT_SECRET` using `jsonwebtoken`.
- JWT payload must contain `userId` and `email`.
- Token expiration must be checked; expired tokens return 401.
- The `auth_jwt` cookie must be set with `httpOnly`, `secure`, and `sameSite` attributes.
- Login/register endpoints must have rate limiting to prevent brute-force attacks.

## 2. Authorization — Ownership Validation

### 2.1 Gateway Layer (NestJS)

Every controller endpoint that accepts a `playerId` (from param, query, or body) MUST verify that the authenticated user owns that player before forwarding to the microservice.

**Rule**: Call `PlayerService.GetPlayerByUserId({ userId: req.user.userId })` and compare the returned player's `id` with the requested `playerId`.

```typescript
const userPlayer = await firstValueFrom(
    this.playerService.GetPlayerByUserId({ userId: req.user.userId })
);
if (userPlayer.player.id !== requestedPlayerId) {
    throw new ForbiddenException();
}
```

Endpoints that accept `inventoryItemId` (remove, equip, unequip) MUST first resolve the item's `playerId` from the InventoryService, then verify ownership against `req.user.userId`.

### 2.2 Microservice Layer (Java)

Every gRPC message that operates on a player-owned resource MUST include an `authenticated_user_id` field (field number 1).

Each gRPC implementation MUST verify that the resource owner's `userId` matches `request.authenticatedUserId` before performing the operation. Examples:

- **PlayerService**: Before updating a player, verify `player.userId == request.authenticatedUserId`.
- **InventoryService**: Before adding/removing/equipping an item, verify the inventory's player `userId` (via join to player service or stored `playerId` lookup) matches `authenticatedUserId`.
- **CombatService**: Before processing combat for a player, verify `player.userId == request.authenticatedUserId`.

### 2.3 Forwarding

The gateway MUST populate `authenticated_user_id` on every gRPC request using `req.user.userId`.

### 2.4 Defense in Depth

Both layers (gateway + microservices) MUST independently validate ownership. Microservices must not trust the gateway implicitly. In case the gateway is bypassed (e.g., direct gRPC access), microservices still enforce authorization.

## 3. Input Validation

- All DTOs in the gateway MUST use `class-validator` decorators.
- All route params MUST use NestJS pipes (`ParseIntPipe`, etc.).
- Every endpoint MUST validate input before forwarding to gRPC.
- Auth endpoints must validate email format and password strength before processing.

## 4. Error Handling

- gRPC errors MUST be caught and mapped to HTTP via `GrpcStatusCode.grpcToHttp()`.
- Unexpected exceptions MUST be caught, logged, and return 500.
- Do NOT expose internal error details (stack traces, database messages) to the client.
- Every gRPC method MUST have a try-catch block.
- Use specific error codes (INVALID_ARGUMENT, NOT_FOUND, UNAUTHENTICATED, PERMISSION_DENIED) rather than generic INTERNAL.

## 5. Secrets & Configuration

- `JWT_SECRET` MUST be a strong, randomly generated value in production (minimum 256 bits).
- No secrets in source code — only in `.env` files (never committed).
- `.env-template` files MUST contain placeholder values only (e.g., `your-jwt-secret-here`).
- Database credentials must be configurable via environment variables, not hardcoded.
- All service addresses (gRPC targets) should be configurable via environment variables, not hardcoded in source.

## 6. Concurrency & Data Integrity

- Inventory equip/unequip operations MUST use pessimistic locking or synchronized access to prevent race conditions.
- Combat reward flow (loot roll, item grant, gold/XP update) should be wrapped in a transaction or use compensating actions for partial failures.
- Tower progress registration should use upsert logic with unique constraints to prevent duplicate entries.

## 7. Logging & Monitoring

- Log authentication attempts (success/failure) without exposing passwords.
- Log authorization failures (403) with user ID and attempted action.
- Log unexpected errors with stack traces at ERROR level.
- Do NOT log sensitive data (passwords, JWT tokens, full request bodies with secrets).

## 8. Dependency & Build Security

- Keep all dependencies up to date. Regularly run `npm audit` (gateway) and Maven dependency checks.
- Docker images should run as a non-root user.
- Include `.dockerignore` to prevent leaking secrets or unnecessary files into images.
- Add `HEALTHCHECK` to every Docker service.
- Use specific version tags for base images (no `latest`).
