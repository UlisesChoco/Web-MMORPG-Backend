# Code Conventions — Web-MMORPG-Backend

## 1. TypeScript / NestJS (Gateway)

### 1.1 DTOs and Validation

- All request DTOs must be **classes** with `class-validator` decorators.
- All POST/PUT bodies must use `ValidationPipe` globally (or per-controller).
- `package.json` must include `class-validator` and `class-transformer` as dependencies.

```typescript
// Good
import { IsEmail, IsInt, IsOptional, MinLength } from 'class-validator';

export class RegisterDTO {
    @IsEmail()
    email: string;

    @MinLength(8)
    password: string;
}

// Bad — no validation
export interface RegisterDTO {
    email: string;
    password: string;
}
```

### 1.2 Route Parameters

- Use typed `@Param()` with NestJS pipes.
- Never use `@Param() params: any`.

```typescript
// Good
@Get(':id')
async getPlayerById(@Param('id', ParseIntPipe) id: number) { ... }

// Bad
@Get(':id')
async getPlayerById(@Param() params: any) { ... }
```

### 1.3 Type Safety

- No `any` types in new code. Create proper interfaces or DTO classes.
- `@Req() req: any` is acceptable only for accessing `req.user` — prefer a typed interface.

```typescript
// Good
interface AuthenticatedRequest extends Request {
    user: { userId: number; email: string };
}

// Acceptable
@Req() req: any  // only when accessing req.user after middleware
```

### 1.4 gRPC Calls

- Use `firstValueFrom()` to convert RxJS Observables to Promises.
- Wrap every gRPC call in try-catch.
- Use `Http.handleHttpErrorResponse(err, response)` for consistent error responses.
- Map protobuf `Long` types to `number` using `.toNumber()`.

```typescript
try {
    const observable = this.playerService.GetPlayerById({ playerId: id });
    const data = await firstValueFrom(observable);
    return data;
} catch (err) {
    return Http.handleHttpErrorResponse(err, response);
}
```

### 1.5 Mappers

- Mapper methods must accept typed interfaces, not `any`.
- Keep mapping logic in separate mapper files, not in controllers.

```typescript
// Good
export class PlayerMapper {
    static toPlayerResponseDTO(data: PlayerResponse): PlayerResponseDTO { ... }
}

// Bad
static toPlayerResponseDTO(data: any): any { ... }
```

### 1.6 Controller Structure

- Each controller implements `OnModuleInit` to resolve gRPC service stubs.
- Inject `ClientGrpc` via constructor with the module's named token.
- Use `@Controller('<prefix>')` with consistent route naming (kebab-case).

```typescript
@Controller('player')
export class PlayerController implements OnModuleInit {
    private playerService: PlayerService;

    constructor(@Inject('PLAYER_PACKAGE') private readonly client: ClientGrpc) {}

    onModuleInit() {
        this.playerService = this.client.getService<PlayerService>('PlayerService');
    }
}
```

## 2. Java / Spring Boot (Microservices)

### 2.1 Package Naming

- All services MUST use `com.chocolatada.<service>` (e.g., `com.chocolatada.auth`, `com.chocolatada.player`).
- Existing code under `com.example.demo` shall be migrated to `com.chocolatada.<service>`.

### 2.2 gRPC Implementation

- Every RPC method MUST have a try-catch block.
- Catch specific domain exceptions first, then generic `Exception` last.
- Use `.asRuntimeException()` (not `.asException()`) for gRPC errors.
- Log meaningful messages with context (ID, operation name).

```java
@Override
public void getPlayerById(GetPlayerByIdRequest request, StreamObserver<PlayerResponse> responseObserver) {
    try {
        PlayerEntity player = playerService.findById(request.getPlayerId());
        responseObserver.onNext(PlayerMapper.toPlayerResponse(player));
        responseObserver.onCompleted();
    } catch (PlayerNotFoundException e) {
        responseObserver.onError(
            Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
    } catch (Exception e) {
        log.error("Unexpected error getting player {}: {}", request.getPlayerId(), e.getMessage(), e);
        responseObserver.onError(
            Status.INTERNAL.withDescription("Error interno del servidor").asRuntimeException());
    }
}
```

### 2.3 JPA & Repositories

- Use parameterized queries (`:param` syntax) — never string concatenation.
- Do NOT override standard Spring Data method names (`findById`, `findAll`) if the semantic changes. Rename to something descriptive (`findByPlayerId`).

```java
// Good — descriptive name, parameterized query
@Query("SELECT p FROM PlayerEntity p WHERE p.userId = :userId")
Optional<PlayerEntity> findByUserId(@Param("userId") Long userId);

// Bad — overrides standard method with different semantic
@Query("... WHERE tpp.playerId = :playerId")
Optional<TowerPlayerProgressEntity> findById(@Param("playerId") Long playerId);
```

### 2.4 Concurrency

- Inventory equip/unequip must use `@Transactional` with pessimistic locking.
- Combat reward flow should be idempotent.

```java
@Transactional
public void equipItem(Long inventoryItemId, int playerLevel) {
    PlayerInventoryItemEntity item = repository.findByIdWithLock(inventoryItemId)
        .orElseThrow(() -> new InvalidInventoryDataException("Item not found"));
    // ...
}
```

### 2.5 Lombok

- Use `@RequiredArgsConstructor` for constructor injection.
- Use `@Slf4j` for logging.
- Use `@Data` for simple DTOs/entities (be mindful of `@EqualsAndHashCode` with JPA proxies).

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class PlayerServiceGrpcImpl extends PlayerServiceGrpc.PlayerServiceImplBase {
    private final IPlayerService playerService;
    // ...
}
```

### 2.6 Configuration

- Use `@ConfigurationPropertiesScan` for loading structured config from `application.yaml`.
- Use `@Value` for simple environment property injection.

## 3. Protobuf

### 3.1 Message Design

- Field numbers must never be reused (use `reserved` for deleted fields).
- Use `int64` for IDs, `int32` for small ranges, `float` for probabilities/rates.
- Use `optional` for fields that may be absent.
- Do NOT include sensitive fields (passwords, secrets) in message definitions unless strictly necessary for transmission.

### 3.2 Ownership & Authentication

- Every request message operating on user-owned data MUST include `int64 authenticated_user_id = 1;` as the first field.
- This is the authoritative user ID extracted from the JWT at the gateway and verified at the microservice.

```protobuf
message GetPlayerByIdRequest {
  int64 authenticated_user_id = 1;  // Added for ownership validation
  int64 player_id = 2;              // Original field shifted
}
```

### 3.3 Proto File Conventions

- Package name should be PascalCase match (e.g., `package Player;`).
- Java package option should follow `com.chocolatada.<service>.grpc` convention.
- Java outer class name should be `<Service>Proto` (e.g., `PlayerProto`).
- Message names should be PascalCase.
- Field names should be snake_case in .proto (converted to camelCase in generated code).
- Services should be named `<Domain>Service` (e.g., `PlayerService`).

## 4. Docker

- Use multi-stage builds for all services.
- Include `.dockerignore` to exclude `target/`, `node_modules/`, `.git/`, `.env`.
- Run containers as non-root user.
- Add `HEALTHCHECK` to every service.
- Use specific version tags for base images (not `latest`).
- Copy `package*.json` separately from source code to leverage Docker layer caching.

```dockerfile
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM node:20-alpine
WORKDIR /app
COPY package*.json ./
RUN npm ci --omit=dev
COPY --from=build /app/dist ./dist
USER node
HEALTHCHECK --interval=30s --timeout=3s CMD node healthcheck.js
CMD ["node", "dist/main"]
```

## 5. Error Handling Pattern

### Gateway

```typescript
try {
    const data = await firstValueFrom(observable);
    return data;
} catch (err) {
    this.logger.error(`[<Service>] Operation failed for <context>: ${err.message}`);
    return Http.handleHttpErrorResponse(err, response);
}
```

### Microservice

```java
try {
    // operation
    responseObserver.onNext(response);
    responseObserver.onCompleted();
} catch (SpecificDomainException e) {
    log.warn("<context>: {}", e.getMessage());
    responseObserver.onError(
        Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());
} catch (Exception e) {
    log.error("Unexpected error: {}", e.getMessage(), e);
    responseObserver.onError(
        Status.INTERNAL.withDescription("Error interno del servidor").asRuntimeException());
}
```
