# Gateway & Microservices Architecture — Web-MMORPG-Backend

## 1. Architecture Overview

The backend follows a **two-tier architecture**:

```
Client (Browser/App)
    |
    | HTTP REST (JSON)
    v
API Gateway (NestJS 11 — TypeScript, Node.js)
    |
    |--- gRPC ---> AuthService       (Spring Boot, :9090)
    |--- gRPC ---> PlayerService     (Spring Boot, :9095)
    |--- gRPC ---> WorldService      (Spring Boot, :9097)
    |--- gRPC ---> InventoryService  (Spring Boot, :9093)
    |--- gRPC ---> CombatService     (Spring Boot, :9092)  ← also acts as gRPC client
    |--- gRPC ---> LootService       (Spring Boot, :9094)
    |--- gRPC ---> TowerService      (Spring Boot, :9096)
    |--- gRPC ---> ClassService      (Spring Boot, :9091)
```

- Clients communicate via **HTTP REST** with the gateway (port 3000).
- The gateway translates each REST request into a **gRPC call** to the appropriate microservice.
- Each microservice owns its own **MySQL database** and runs in a Docker container.
- **CombatService** is the only microservice that makes gRPC calls to other services (player, world, class, loot, inventory) to process combat rounds.

---

## 2. API Gateway (NestJS)

### 2.1 Entry Point

`gateway/src/main.ts` — bootstraps the NestJS app, attaches `cookie-parser`, configures CORS, and starts listening:

```typescript
import { NestFactory } from '@nestjs/core';
import { AppModule } from './app.module';
import cookieParser from 'cookie-parser';
import * as dotenv from 'dotenv';

dotenv.config();

async function bootstrap() {
  const app = await NestFactory.create(AppModule);

  app.use(cookieParser());

  app.enableCors({
    origin: [
       "http://localhost:6767",
       "http://ulisesjustosaucedo.tech",
       "https://ulisesjustosaucedo.tech"
    ],
    credentials: true
  });

  await app.listen(process.env.PORT ?? 3000);
}
bootstrap();
```

### 2.2 Root Module with Global Auth Middleware

`gateway/src/app.module.ts` — imports all domain modules and applies `AuthMiddleware` to every route except `/auth/*`:

```typescript
import { MiddlewareConsumer, Module, NestModule, RequestMethod } from '@nestjs/common';
import { AuthModule } from './auth/auth.module';
import { AuthMiddleware } from './auth/auth.middleware';
import { PlayerClassModule } from './class/module/player-class.module';
import { PlayerClassModifiersModule } from './class/module/player-class-modifiers.module';
import { CombatModule } from './combat/module/combat.module';
import { CombatHistoryModule } from './combat/module/combat-history.module';
import { FatalCombatReplayModule } from './combat/module/fatal-combat-replay.module';
import { InventoryModule } from './inventory/module/inventory.module';
import { ItemModule } from './inventory/module/item.module';
import { LootModule } from './loot/module/loot.module';
import { PlayerModule } from './player/module/player.module';
import { TowerModule } from './tower/module/tower.module';
import { TowerPlayerProgressModule } from './tower/module/tower-player-progress.module';
import { TowerEnemyModule } from './tower/module/tower-enemy.module';
import { EnemyModule } from './world/module/enemy.module';
import { MapModule } from './world/module/map.module';
import { NpcItemModule } from './world/module/npc-item.module';
import { NpcModule } from './world/module/npc.module';

@Module({
  imports: [
    AuthModule,
    PlayerClassModule, PlayerClassModifiersModule,
    CombatModule, CombatHistoryModule, FatalCombatReplayModule,
    InventoryModule, ItemModule,
    LootModule,
    PlayerModule,
    TowerModule, TowerPlayerProgressModule, TowerEnemyModule,
    EnemyModule, MapModule, NpcItemModule, NpcModule
  ],
})
export class AppModule implements NestModule {
  configure(consumer: MiddlewareConsumer) {
    consumer
      .apply(AuthMiddleware)
      .exclude({ path: '/auth/*path', method: RequestMethod.ALL })
      .forRoutes('*');
  }
}
```

### 2.3 JWT Auth Middleware

`gateway/src/auth/auth.middleware.ts` — reads the `auth_jwt` cookie, verifies it with `jsonwebtoken`, and attaches the decoded payload to `req.user`:

```typescript
import { Injectable, NestMiddleware, UnauthorizedException } from "@nestjs/common";
import * as jwt from 'jsonwebtoken';

@Injectable()
export class AuthMiddleware implements NestMiddleware {
    use(req: any, res: any, next: (error?: any) => void) {
        if(!req.cookies["auth_jwt"])
            throw new UnauthorizedException('No existe token de autenticación');

        try {
            const token = req.cookies["auth_jwt"];

            const decodedToken = jwt.verify(token, process.env.JWT_SECRET as string);

            req.user = decodedToken;

            next();
        } catch (err) {
            if(err instanceof jwt.JsonWebTokenError)
                throw new UnauthorizedException('Token inválido');

            if(err instanceof jwt.TokenExpiredError)
                throw new UnauthorizedException('El token ha expirado');
        }
    }
}
```

### 2.4 gRPC Client Module Pattern

Each domain module registers a gRPC client via `ClientsModule.register()`. For example, `AuthModule` (`gateway/src/auth/auth.module.ts`):

```typescript
import { Module } from "@nestjs/common";
import { AuthController } from "./auth.controller";
import { ClientsModule, Transport } from "@nestjs/microservices";

@Module({
    imports: [
        ClientsModule.register([
            {
                name: 'AUTH_PACKAGE',
                transport: Transport.GRPC,
                options: {
                    url: 'auth:9090',
                    package: 'Auth',
                    protoPath: './src/auth/proto/user.proto',
                }
            }
        ])
    ],
    controllers: [AuthController],
    providers: []
})
export class AuthModule {}
```

Similarly, `PlayerModule` points to `player:9095`:

```typescript
ClientsModule.register([
    {
        name: 'PLAYER_PACKAGE',
        transport: Transport.GRPC,
        options: {
            url: 'player:9095',
            package: 'Player',
            protoPath: 'src/player/proto/player.proto'
        }
    }
])
```

### 2.5 Controller → gRPC Call Flow

A controller injects the `ClientGrpc` token, resolves the gRPC service in `OnModuleInit`, and calls it using RxJS observables converted to promises via `firstValueFrom()`.

**AuthController** (`gateway/src/auth/auth.controller.ts`):

```typescript
@Controller('auth')
export class AuthController implements OnModuleInit {
    private authService: AuthService;
    private readonly logger = new Logger(AuthController.name);

    constructor(@Inject('AUTH_PACKAGE') private readonly client: ClientGrpc) {}

    onModuleInit() {
        this.authService = this.client.getService<AuthService>('UserService');
    }

    @Post('login')
    @HttpCode(HttpStatus.OK)
    async login(
        @Body() loginDTO: LoginDTO,
        @Res({ passthrough: true }) response: Response
    ) {
        try {
            const observable = this.authService.LoginUser({
                email: loginDTO.email,
                password: loginDTO.password
            });

            const data = await firstValueFrom(observable);

            const decoded = jwt.verify(data.jwt, process.env.JWT_SECRET as string) as jwt.JwtPayload;
            if (!decoded || typeof decoded.exp !== 'number')
                throw new Error('El microservicio Auth devolvió un token inválido');

            const expiresAt = new Date(decoded.exp * 1000);

            response.cookie('auth_jwt', data.jwt, {
                httpOnly: true,
                secure: true,
                sameSite: 'none',
                maxAge: expiresAt.getTime() - Date.now()
            });

            return data;
        } catch (err) {
            return Http.handleHttpErrorResponse(err, response);
        }
    }
}
```

**PlayerController** (`gateway/src/player/controller/player.controller.ts`):

```typescript
@Controller('player')
export class PlayerController implements OnModuleInit {
    private playerService: PlayerService;

    constructor(@Inject('PLAYER_PACKAGE') private readonly client: ClientGrpc) {}

    onModuleInit() {
        this.playerService = this.client.getService<PlayerService>('PlayerService');
    }

    @Get(':id')
    async getPlayerById(
        @Param() params: any,
        @Res({ passthrough: true }) response: Response
    ) {
        try {
            const request = { playerId: params.id };
            const observable = this.playerService.GetPlayerById(request);
            const data = await firstValueFrom(observable);
            const finalData = PlayerMapper.toPlayerResponseDTO(data);
            return finalData;
        } catch (err) {
            return Http.handleHttpErrorResponse(err, response);
        }
    }
    // ... more endpoints (GetPlayerByUserId, GetTopPlayersByLevel, UpdatePlayer, DeletePlayer)
}
```

**CombatController** (`gateway/src/combat/controller/combat.controller.ts`):

```typescript
@Controller('combat')
export class CombatController implements OnModuleInit {
    private combatService: CombatService;

    constructor(@Inject('COMBAT_PACKAGE') private readonly client: ClientGrpc) {}

    onModuleInit() {
        this.combatService = this.client.getService<CombatService>('CombatService');
    }

    @Post('process')
    @HttpCode(HttpStatus.OK)
    async processCombat(
        @Body() dto: ProcessCombatDTO,
        @Res({ passthrough: true }) response: Response
    ) {
        try {
            const request: ProcessCombatRequest = {
                playerId: dto.playerId,
                enemyId: dto.enemyId,
            };

            const observable = this.combatService.ProcessCombat(request);
            const data = await firstValueFrom(observable);
            const finalData = CombatMapper.toProcessCombatResponseDTO(data);

            return finalData;
        } catch(err) {
            return Http.handleHttpErrorResponse(err, response);
        }
    }
}
```

### 2.6 gRPC → HTTP Error Mapping

The gateway maps gRPC status codes to HTTP status codes consistently:

`gateway/src/common/grpc/grpc.status.code.ts`:

```typescript
enum GrpcStatus {
    INVALID_ARGUMENT = 3,
    NOT_FOUND = 5,
    ALREADY_EXISTS = 6,
    PERMISSION_DENIED = 7,
    INTERNAL = 13,
    UNAUTHENTICATED = 16
}

export class GrpcStatusCode {
    static grpcToHttp(grpcCode: number): number {
        switch (grpcCode) {
            case GrpcStatus.INVALID_ARGUMENT: return HttpStatus.BAD_REQUEST;
            case GrpcStatus.NOT_FOUND: return HttpStatus.NOT_FOUND;
            case GrpcStatus.ALREADY_EXISTS: return HttpStatus.CONFLICT;
            case GrpcStatus.INTERNAL: return HttpStatus.SERVICE_UNAVAILABLE;
            case GrpcStatus.UNAUTHENTICATED: return HttpStatus.UNAUTHORIZED;
            case GrpcStatus.PERMISSION_DENIED: return HttpStatus.FORBIDDEN;
            default: return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }
}
```

`gateway/src/common/http/http.handle.response.ts`:

```typescript
export class Http {
    static handleHttpErrorResponse(error: any, response: Response) {
        const statusCode = GrpcStatusCode.grpcToHttp(error.code);
        response.status(statusCode);
        return { "code": statusCode, "details": error.details };
    }
}
```

### 2.7 Dockerfile

The gateway Dockerfile does a multi-stage build, copies `proto` files into the image for runtime gRPC resolution:

```dockerfile
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

FROM node:20-alpine
WORKDIR /app
COPY package*.json ./
RUN npm install --omit=dev

RUN mkdir -p src/auth/proto src/class/proto src/combat/proto \
    src/inventory/proto src/loot/proto src/player/proto \
    src/tower/proto src/world/proto

COPY --from=build /app/dist ./dist
COPY --from=build /app/src/auth/proto/*.proto ./src/auth/proto
COPY --from=build /app/src/class/proto/*.proto ./src/class/proto/
COPY --from=build /app/src/combat/proto/*.proto ./src/combat/proto/
COPY --from=build /app/src/inventory/proto/*.proto ./src/inventory/proto/
COPY --from=build /app/src/loot/proto/*.proto ./src/loot/proto/
COPY --from=build /app/src/player/proto/*.proto ./src/player/proto/
COPY --from=build /app/src/tower/proto/*.proto ./src/tower/proto/
COPY --from=build /app/src/world/proto/*.proto ./src/world/proto/

CMD ["node", "dist/main"]
```

---

## 3. Microservices (8 × Spring Boot + gRPC)

All microservices share a common foundation:

| Property | Value |
|---|---|
| Language | Java 17 (Amazon Corretto) |
| Framework | Spring Boot 4.0.0 |
| Build | Maven (`pom.xml`) |
| gRPC | `spring-grpc-spring-boot-starter` + `protobuf-maven-plugin` |
| Database | MySQL via Spring Data JPA |
| Persistence | Each service has own DB + `sql/init.sql` |
| Config | `.env-template` + optional `application.yaml` |

### 3.1 AuthService (port 9090)

**Purpose**: User registration, login, JWT generation, email verification.

**Entry point** — standard Spring Boot application:

```java
@SpringBootApplication
public class AuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }
}
```

**Database schema** (`sql/init.sql`):

```sql
CREATE DATABASE IF NOT EXISTS `auth`;
USE `auth`;

CREATE TABLE IF NOT EXISTS `users` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    status ENUM('PENDING', 'ACTIVE', 'BANNED') NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

**gRPC service implementation** — each RPC method catches domain exceptions and maps them to gRPC status codes:

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceGrpcImpl extends UserServiceGrpc.UserServiceImplBase {

    private final IUserService userService;
    private final JwtTokenProvider jwtTokenProvider;
    private final IMailService mailService;

    @Override
    public void registerUser(RegisterUserRequest request, StreamObserver<RegisterUserResponse> responseObserver) {
        try {
            UserEntity newUser = userService.registerUser(request.getEmail(), request.getPassword());
            String verificationToken = jwtTokenProvider.generateVerificationToken(newUser.getId(), newUser.getEmail());
            String verificationLink = verificationBaseUrl + "?token=" + verificationToken;

            try {
                mailService.sendVerificationEmail(newUser.getEmail(), verificationLink);
            } catch (Exception e) {
                log.error("Error al enviar correo de verificación: "+ e.getMessage());
            }

            RegisterUserResponse response = RegisterUserResponse.newBuilder()
                .setMessage("Usuario registrado exitosamente. Verifica tu correo electrónico")
                .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (InvalidUserDataException e) {
            responseObserver.onError(
                Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asException());
        } catch (UserAlreadyExistsException e) {
            responseObserver.onError(
                Status.ALREADY_EXISTS.withDescription(e.getMessage()).asException());
        } catch (Exception e) {
            responseObserver.onError(
                Status.INTERNAL.withDescription("Error interno del servidor").asException());
        }
    }

    @Override
    public void loginUser(LoginUserRequest request, StreamObserver<LoginUserResponse> responseObserver) {
        try {
            UserEntity user = userService.loginUser(request.getEmail(), request.getPassword());
            String jwt = jwtTokenProvider.generateToken(user.getId(), user.getEmail());
            LoginUserResponse response = LoginUserResponse.newBuilder()
                .setMessage("Login exitoso").setJwt(jwt).build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (InvalidCredentialsException e) {
            responseObserver.onError(
                Status.UNAUTHENTICATED.withDescription(e.getMessage()).asException());
        } catch (UserNotActiveException e) {
            responseObserver.onError(
                Status.PERMISSION_DENIED.withDescription(e.getMessage()).asException());
        }
        // ...
    }
}
```

**gRPC contract** (`user.proto`):

```protobuf
syntax = "proto3";
package Auth;
option java_package = "com.chocolatada.auth.grpc";

service UserService {
  rpc RegisterUser(RegisterUserRequest) returns (RegisterUserResponse);
  rpc LoginUser(LoginUserRequest) returns (LoginUserResponse);
}

message RegisterUserRequest {
  string email = 1;
  string password = 2;
}
message LoginUserRequest {
  string email = 1;
  string password = 2;
}
message LoginUserResponse {
  string message = 1;
  string jwt = 2;
}
```

**Environment template** (`.env-template`):

```
GRPC_SERVER_PORT=9090
JWT_SECRET=mega-super-private-key
DB_URL=jdbc:mysql://db:3306/auth
DB_USERNAME=root
DB_PASSWORD=root
MAIL_HOST=mailhog
MAIL_PORT=1025
MAIL_FROM=noreply@chocolatada.com
```

**Dockerfile**:

```dockerfile
FROM maven:3.9.15-amazoncorretto-17 AS build
WORKDIR /app
COPY . .
RUN mvn clean package -DskipTests

FROM amazoncorretto:17-al2-native-headless
WORKDIR /app
COPY --from=build /app/target/auth.jar .
CMD ["java", "-jar", "auth.jar"]
```

**POM dependencies** (shared pattern across all services):

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.0.0</version>
</parent>
<properties>
    <java.version>17</java.version>
    <grpc.version>1.77.0</grpc.version>
    <spring-grpc.version>1.0.0</spring-grpc.version>
</properties>
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.grpc</groupId>
        <artifactId>spring-grpc-spring-boot-starter</artifactId>
    </dependency>
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>
    <!-- service-specific deps: spring-security-crypto, java-jwt, spring-boot-starter-mail -->
</dependencies>
```

### 3.2 PlayerService (port 9095)

**Purpose**: CRUD for player characters (avatar entities).

**gRPC contract** (`player.proto`):

```protobuf
syntax = "proto3";
package Player;
option java_package = "com.chocolatada.player.grpc";

service PlayerService {
  rpc GetPlayerById(GetPlayerByIdRequest) returns (PlayerResponse);
  rpc GetPlayerByUserId(GetPlayerByUserIdRequest) returns (PlayerResponse);
  rpc GetTopPlayersByLevel(TopPlayersRequest) returns (TopPlayersResponse);
  rpc UpdatePlayer(UpdatePlayerRequest) returns (UpdatePlayerResponse);
  rpc DeletePlayer(DeletePlayerRequest) returns (DeletePlayerResponse);
  rpc MarkPlayerAsDead(MarkPlayerAsDeadRequest) returns (MarkPlayerAsDeadResponse);
}

message Player {
  int64 id = 1;
  int64 user_id = 2;
  int64 class_id = 3;
  string name = 4;
  bool alive = 5;
  int32 gold = 6;
  int32 level = 7;
  int32 experience = 8;
  int32 experience_limit = 9;
  int32 free_stat_points = 10;
  int32 hp_bonus = 11;
  int32 atk_bonus = 12;
  int32 def_bonus = 13;
  int32 stamina_bonus = 14;
  int32 accuracy_bonus = 15;
  int32 evasion_bonus = 16;
}
```

**gRPC implementation** — delegates to JPA service layer, maps exceptions to gRPC status codes:

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class PlayerServiceGrpcImpl extends PlayerServiceGrpc.PlayerServiceImplBase {
    private final IPlayerService playerService;

    @Override
    public void getPlayerById(GetPlayerByIdRequest request, StreamObserver<PlayerResponse> responseObserver) {
        try {
            Long playerId = request.getPlayerId();
            PlayerEntity player = playerService.findById(playerId);
            PlayerResponse response = PlayerMapper.toPlayerResponse(player);
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (InvalidPlayerDataException e) {
            responseObserver.onError(Status.NOT_FOUND
                .withDescription(e.getMessage()).asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                .withDescription("Error interno del servidor").asRuntimeException());
        }
    }

    @Override
    public void updatePlayer(UpdatePlayerRequest request, StreamObserver<UpdatePlayerResponse> responseObserver) {
        try {
            Long playerId = request.getPlayerId();
            PlayerUpdateDTO updateDTO = PlayerMapper.toPlayerUpdateDTO(request.getUpdates());
            playerService.update(playerId, updateDTO);
            UpdatePlayerResponse response = UpdatePlayerResponse.newBuilder()
                .setMessage("Success").build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (InvalidPlayerDataException e) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                .withDescription(e.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void markPlayerAsDead(MarkPlayerAsDeadRequest request, StreamObserver<MarkPlayerAsDeadResponse> responseObserver) {
        try {
            Long playerId = request.getPlayerId();
            playerService.markPlayerAsDead(playerId);
            responseObserver.onNext(MarkPlayerAsDeadResponse.newBuilder().setMessage("Success").build());
            responseObserver.onCompleted();
        } catch (InvalidPlayerDataException e) {
            responseObserver.onError(Status.NOT_FOUND
                .withDescription(e.getMessage()).asRuntimeException());
        }
    }
}
```

### 3.3 WorldService (port 9097)

**Purpose**: Provides game world data — enemies, maps, NPCs, NPC shop items.

**gRPC service** — `EnemyService`:

```protobuf
syntax = "proto3";
package World;
option java_package = "com.chocolatada.world.grpc";

enum EnemyType {
  ENEMY_TYPE_UNSPECIFIED = 0;
  NORMAL = 1;
  ELITE = 2;
  BOSS = 3;
  MINIBOSS = 4;
  LEGENDARY = 5;
}

message Enemy {
  int64 id = 1;
  string name = 2;
  string description = 3;
  EnemyType type = 4;
  int32 level = 5;
  int32 experience = 6;
  int32 gold = 7;
  float crit_rate = 8;
  float crit_damage = 9;
  int32 hp = 10;
  int32 atk = 11;
  int32 def = 12;
  int32 stamina = 13;
  int32 accuracy = 14;
  int32 evasion = 15;
}

service EnemyService {
  rpc GetEnemyById(GetEnemyByIdRequest) returns (GetEnemyResponse);
}
```

**Implementation** (`EnemyServiceGrpcImpl`):

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class EnemyServiceGrpcImpl extends EnemyServiceGrpc.EnemyServiceImplBase {
    private final IEnemyService enemyService;

    @Override
    public void getEnemyById(GetEnemyByIdRequest request,
                             StreamObserver<GetEnemyResponse> responseObserver) {
        try {
            long enemyId = request.getEnemyId();
            EnemyDTO enemy = enemyService.findById(enemyId);
            GetEnemyResponse response = GetEnemyResponse.newBuilder()
                .setEnemy(MapMapper.toGrpcEnemy(enemy)).build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (EnemyNotFoundException e) {
            responseObserver.onError(Status.NOT_FOUND
                .withDescription(e.getMessage()).asRuntimeException());
        }
    }
}
```

WorldService also exposes `MapService`, `NPCService`, and `NPCItemService` via the same gRPC package.

### 3.4 InventoryService (port 9093)

**Purpose**: Item definitions, player inventory management, equipment system.

**Entry point** — uses `@ConfigurationPropertiesScan` to load item definitions from `application.yaml`:

```java
@SpringBootApplication
@ConfigurationPropertiesScan
public class InventoryApplication {
    public static void main(String[] args) {
        SpringApplication.run(InventoryApplication.class, args);
    }
}
```

**Item definitions** (`application.yaml`):

```yaml
config:
  items:
    - name: "Espada de madera"
      description: "Una espada básica hecha de madera."
      gold: 100
      required-level: 1
      type: "WEAPON"
      slot: "MAIN_HAND"
      hp-bonus: 0
      atk-bonus: 10
      def-bonus: 0
      stamina-bonus: -5
      accuracy-bonus: 5
      evasion-bonus: 0
      crit-rate-bonus: 3
      crit-damage-bonus: 10

    - name: "Pechera de cuero"
      description: "Una pechera ligera hecha de cuero resistente."
      gold: 150
      required-level: 2
      type: "ARMOR"
      slot: "CHEST"
      hp-bonus: 10
      atk-bonus: 0
      def-bonus: 35
      stamina-bonus: -10
      accuracy-bonus: -5
      evasion-bonus: -5
      crit-rate-bonus: 0
      crit-damage-bonus: 0
```

### 3.5 CombatService (port 9092)

**Purpose**: Turn-based combat engine. This is the **most complex service** — it also acts as a **gRPC client** to five other services.

**gRPC client configuration** (`GrpcClientConfiguration`):

```java
@Configuration
@RequiredArgsConstructor
public class GrpcClientConfiguration {
    private final GrpcChannelFactory channelFactory;

    private final String ENEMY_SERVICE_ADDRESS = "world:9097";
    private final String PLAYER_SERVICE_ADDRESS = "player:9095";
    private final String PLAYER_CLASS_SERVICE_ADDRESS = "class:9091";
    private final String LOOT_SERVICE_ADDRESS = "loot:9094";
    private final String INVENTORY_SERVICE_ADDRESS = "inventory:9093";

    @Bean
    EnemyServiceGrpc.EnemyServiceBlockingStub enemyStub() {
        return EnemyServiceGrpc
                .newBlockingStub(channelFactory.createChannel(ENEMY_SERVICE_ADDRESS));
    }

    @Bean
    PlayerServiceGrpc.PlayerServiceBlockingStub playerStub() {
        return PlayerServiceGrpc
                .newBlockingStub(channelFactory.createChannel(PLAYER_SERVICE_ADDRESS));
    }

    @Bean
    PlayerClassServiceGrpc.PlayerClassServiceBlockingStub classStub() {
        return PlayerClassServiceGrpc
                .newBlockingStub(channelFactory.createChannel(PLAYER_CLASS_SERVICE_ADDRESS));
    }

    @Bean
    LootServiceGrpc.LootServiceBlockingStub lootStub() {
        return LootServiceGrpc
                .newBlockingStub(channelFactory.createChannel(LOOT_SERVICE_ADDRESS));
    }

    @Bean
    InventoryServiceGrpc.InventoryServiceBlockingStub inventoryStub() {
        return InventoryServiceGrpc
                .newBlockingStub(channelFactory.createChannel(INVENTORY_SERVICE_ADDRESS));
    }
}
```

**Combat flow** (`CombatServiceGrpcImpl.processCombat`):

```java
@Override
public void processCombat(ProcessCombatRequest request,
                          StreamObserver<ProcessCombatResponse> responseObserver) {
    try {
        Long playerId = request.getPlayerId();
        Long enemyId = request.getEnemyId();

        // 1. Fetch player from PlayerService (gRPC)
        Entity player = playerStubClientServiceGrpc.getPlayer(playerId);

        // 2. Fetch equipment bonuses from InventoryService (gRPC)
        Entity equipmentStats = inventoryStubClientServiceGrpc.getEquipmentStatBonus(playerId);
        player.incrementStats(equipmentStats);

        // 3. Fetch enemy from WorldService (gRPC)
        Enemy enemyGrpc = enemyStubClientServiceGrpc.getEnemy(enemyId);
        Entity enemy = EntityMapper.toEntity(enemyGrpc);

        // 4. Run turn-based combat simulation
        Combat combat = combatService.processCombat(player, enemy);

        // 5. Persist combat history
        CombatHistoryEntity combatHistoryEntity = CombatHistoryEntity.builder()
                .playerId(playerId).enemyId(enemyId)
                .totalTurns(combat.getTotalTurns()).wasFatal(combat.getWasFatal())
                .date(LocalDate.now()).build();
        combatHistoryEntity = combatHistoryService.save(combatHistoryEntity);

        // 6. If fatal → save replay; if survived → roll loot (gRPC)
        if (combat.getWasFatal()) {
            fatalCombatReplayService.save(FatalCombatReplayEntity.builder()
                .combatHistory(combatHistoryEntity)
                .turnLog(objectMapper.writeValueAsString(turns)).build());
        } else {
            loot = lootStubClientServiceGrpc.roll(enemyGrpc);                                           // → LootService
            inventoryStubClientServiceGrpc.addItemToInventory(playerId, loot.getItemId());               // → InventoryService
            playerStubClientServiceGrpc.updatePlayerData(playerId, enemyGrpc.getGold(), enemyGrpc.getExperience()); // → PlayerService
        }

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    } catch (StatusRuntimeException e) {
        responseObserver.onError(e);
    } catch (Exception e) {
        responseObserver.onError(
            Status.INTERNAL.withDescription("Error interno del servidor").asRuntimeException());
    }
}
```

**Combat domain model** — a pure Java POJO (not persisted) that holds turn history:

```java
@Data
@AllArgsConstructor
@Builder
@ToString
public class Combat {
    private Long combatHistoryId;
    private Boolean wasFatal;
    private Integer totalTurns;
    private List<CombatTurn> turns;
    private Loot loot;

    public Combat() {
        this.turns = new ArrayList<>();
    }
}
```

**gRPC contract** (`combat.proto`):

```protobuf
syntax = "proto3";
package Combat;
option java_package = "com.chocolatada.combat.grpc";

service CombatService {
  rpc ProcessCombat(ProcessCombatRequest) returns (ProcessCombatResponse);
}

message ProcessCombatRequest {
  int64 player_id = 1;
  int64 enemy_id = 2;
}

message ProcessCombatResponse {
  int64 combat_id = 1;
  bool was_fatal = 2;
  int32 total_turns = 3;
  repeated CombatTurnGrpc turns = 4;
  LootGrpc loot = 5;
}
```

### 3.6 LootService (port 9094)

**Purpose**: Manages enemy drop tables and loot rolling with probability.

**gRPC implementation** (`EnemyItemDropServiceGrpcImpl`):

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class EnemyItemDropServiceGrpcImpl extends LootServiceGrpc.LootServiceImplBase {
    private final IEnemyItemDropService enemyItemDropService;

    @Override
    public void getEnemyDropTable(GetEnemyDropTableRequest request,
                                  StreamObserver<GetEnemyDropTableResponse> responseObserver) {
        try {
            long enemyId = request.getEnemyId();
            List<EnemyItemDropDTO> dropTable = enemyItemDropService.findEnemyDropTableByEnemyId(enemyId);
            GetEnemyDropTableResponse response = GetEnemyDropTableResponse.newBuilder()
                .addAllDropTable(EnemyItemDropMapper.toLootItems(dropTable)).build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                .withDescription("Error interno del servidor").withCause(e).asRuntimeException());
        }
    }

    @Override
    public void rollEnemyLoot(RollEnemyLootRequest request,
                              StreamObserver<RollEnemyLootResponse> responseObserver) {
        try {
            long enemyId = request.getEnemyId();
            LootDTO lootResult = enemyItemDropService.rollEnemyLoot(enemyId);
            RollEnemyLootResponse response = EnemyItemDropMapper.toRollEnemyLootResponse(lootResult);
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) { /* ... */ }
    }
}
```

**Drop table configuration** (`application.yaml`):

```yaml
loot-tables:
  enemy-item-drops:
    - enemy-id: 1
      item-id: 1
      probability: 0.7
    - enemy-id: 1
      item-id: 2
      probability: 0.6
    - enemy-id: 1
      item-id: 3
      probability: 0.5
    - enemy-id: 1
      item-id: 4
      probability: 0.1
```

### 3.7 TowerService (port 9096)

**Purpose**: Tower/dungeon floor management — defines floors with level ranges.

**Entry point**:

```java
@SpringBootApplication
@ConfigurationPropertiesScan
public class TowerApplication {
    public static void main(String[] args) {
        SpringApplication.run(TowerApplication.class, args);
    }
}
```

Entities: `TowerEntity`, `TowerEnemyEntity`, `TowerPlayerProgressEntity`.

### 3.8 ClassService (port 9091)

**Purpose**: Player class definitions with base stats and level-up modifiers.

**Entry point** — note the different package (`com.example.demo`):

```java
@SpringBootApplication
@ConfigurationPropertiesScan
public class ClassApplication {
    public static void main(String[] args) {
        SpringApplication.run(ClassApplication.class, args);
    }
}
```

**gRPC implementation** — fetches class stats and scales them by level:

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class PlayerClassServiceGrpcImpl extends PlayerClassServiceGrpc.PlayerClassServiceImplBase {
    private final IPlayerClassService playerClassService;
    private final IPlayerClassStatsService playerClassStatsService;

    @Override
    public void getClassById(GetClassByIdRequest request, StreamObserver<GetClassByIdResponse> responseObserver) {
        try {
            Long classId = request.getClassId();
            PlayerClassEntity playerClass = playerClassService.findById(classId);
            ClassData classData = PlayerClassMapper.toClassData(playerClass);
            GetClassByIdResponse response = GetClassByIdResponse.newBuilder()
                .setMessage("Success").setData(classData).build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (InvalidPlayerClassDataException e) {
            responseObserver.onError(Status.NOT_FOUND
                .withDescription(e.getMessage()).asException());
        }
    }

    @Override
    public void getScaledClassStats(GetScaledClassStatsRequest request,
                                    StreamObserver<GetScaledClassStatsResponse> responseObserver) {
        Long classId = request.getClassId();
        BonusStatsDTO bonus = BonusStatsMapper.toBonusStatsDto(request.getBonus());
        int level = request.getLevel();
        PlayerStatsDTO stats = playerClassStatsService.getScaledPlayerClassStats(classId, bonus, level);
        // ... maps and returns scaled stats
    }
}
```

**Class definitions** (`application.yaml`):

```yaml
game:
  classes:
    - name: Warrior
      description: "A strong melee fighter with high defense."
      crit-rate: 5
      crit-damage: 150
      hp: 150
      atk: 30
      def: 20
      stamina: 50
      accuracy: 20
      evasion: 10

config:
  modifiers:
    - name: "Warrior"
      hp-modifier: 1.2
      atk-modifier: 1.1
      def-modifier: 1.3
      stamina-modifier: 1.0
      accuracy-modifier: 1.0
      evasion-modifier: 1.0
```

---

## 4. Inter-Service Communication

### 4.1 Client → Gateway: HTTP REST

The gateway exposes REST endpoints (JSON). Example call flow for combat:

```
POST /combat/process  { "playerId": 1, "enemyId": 5 }
  → Gateaway CombatController
    → grpc CombatService.ProcessCombat (→ CombatService :9092)
      → grpc PlayerService.GetPlayerById (→ PlayerService :9095)
      → grpc InventoryService.GetEquipmentStatBonus (→ InventoryService :9093)
      → grpc EnemyService.GetEnemyById (→ WorldService :9097)
      → grpc LootService.RollEnemyLoot (→ LootService :9094)
      → grpc InventoryService.AddItemToInventory (→ InventoryService :9093)
      → grpc PlayerService.UpdatePlayer (→ PlayerService :9095)
```

### 4.2 Gateway → Microservices: gRPC (reactive)

The gateway uses NestJS `@nestjs/microservices` with `Transport.GRPC`. Each module registers a `ClientGrpc` pointing to the Docker hostname of the target service. Calls are made via RxJS `Observable` and resolved with `firstValueFrom()`.

| Gateway Module | gRPC Package | Target | Proto File |
|---|---|---|---|
| AuthModule | `Auth` | `auth:9090` | `auth/proto/user.proto` |
| PlayerModule | `Player` | `player:9095` | `player/proto/player.proto` |
| EnemyModule | `World` | `world:9097` | `world/proto/enemy.proto` |
| MapModule | `World` | `world:9097` | `world/proto/map.proto` |
| NpcModule | `World` | `world:9097` | `world/proto/npc.proto` |
| NpcItemModule | `World` | `world:9097` | `world/proto/npc_item.proto` |
| InventoryModule | `Inventory` | `inventory:9093` | `inventory/proto/inventory.proto` |
| ItemModule | `Inventory` | `inventory:9093` | `inventory/proto/item.proto` |
| CombatModule | `Combat` | `combat:9092` | `combat/proto/combat.proto` |
| LootModule | `Loot` | `loot:9094` | `loot/proto/loot.proto` |
| TowerModule | `Tower` | `tower:9096` | `tower/proto/tower.proto` |
| PlayerClassModule | `Class` | `class:9091` | `class/proto/player_class.proto` |

### 4.3 Microservice → Microservice: gRPC (blocking stubs)

The **CombatService** is the only microservice that calls others directly. It uses `GrpcChannelFactory` from Spring gRPC to create **blocking stubs**:

```
CombatService
  → PlayerService (player:9095) — get player, update player gold/exp
  → WorldService  (world:9097)  — get enemy stats
  → ClassService  (class:9091)  — get class stat scaling
  → LootService   (loot:9094)   — roll for item drops
  → InventoryService (inventory:9093) — get equipment bonuses, add items
```

### 4.4 No Message Queue

All communication is **synchronous gRPC**. There is no message broker (RabbitMQ, Kafka, etc.) in the architecture.

---

## 5. Deployment & Configuration

### 5.1 Docker Networking

Services communicate using Docker Compose service names (resolved via the internal Docker DNS):

| Hostname | Service | Port |
|---|---|---|
| `gateway` | NestJS Gateway | 3000 |
| `auth` | AuthService | 9090 |
| `class` | ClassService | 9091 |
| `combat` | CombatService | 9092 |
| `inventory` | InventoryService | 9093 |
| `loot` | LootService | 9094 |
| `player` | PlayerService | 9095 |
| `tower` | TowerService | 9096 |
| `world` | WorldService | 9097 |

### 5.2 Database-per-Service

Each microservice owns a dedicated MySQL database created via `sql/init.sql`:

| Service | Database | Key Tables |
|---|---|---|
| Auth | `auth` | `users` |
| Player | `player` | `players` |
| World | `world` | `enemies`, `maps`, `npcs`, `npc_items` |
| Inventory | `inventory` | `items`, `player_inventory_items` |
| Combat | `combat` | `combat_history`, `fatal_combat_replays` |
| Loot | `loot` | `enemy_item_drops` |
| Tower | `tower` | `towers`, `tower_enemies`, `tower_player_progress` |
| Class | `class` | `player_classes`, `player_class_modifiers` |

### 5.3 Configuration

Each service has:
- `.env-template` — environment variables (gRPC port, DB credentials, JWT secret, mail settings)
- `application.yaml` — game data definitions where applicable (items, loot tables, classes, tower floors)

Gateway config (`.env-template`):

```
JWT_SECRET=mega-super-private-key
```

AuthService config (`.env-template`):

```
GRPC_SERVER_PORT=9090
JWT_SECRET=mega-super-private-key
DB_URL=jdbc:mysql://db:3306/auth
DB_USERNAME=root
DB_PASSWORD=root
MAIL_HOST=mailhog
MAIL_PORT=1025
MAIL_FROM=noreply@chocolatada.com
```

---

## 6. Summary

| Layer | Technology | Role |
|---|---|---|
| API Gateway | NestJS 11 (TypeScript) | HTTP endpoint exposure, JWT auth, gRPC routing, error mapping |
| Microservices | Spring Boot 4.0.0 (Java 17) | Domain logic, persistence, gRPC service providers |
| Inter-service | gRPC (protobuf) | All service-to-service communication |
| Transport | HTTP (client→gateway), gRPC (gateway→services, service→service) | Synchronous request/reply |
| Database | MySQL (per service) | Persistence |
| Containerization | Docker (multi-stage builds) | Deployment |

---

## 7. Strengths & Weaknesses

### 7.1 Strengths

**1. Clean architecture with clear service boundaries.**
Each domain (auth, player, combat, inventory, etc.) is isolated in its own microservice with its own database. This follows the Database-per-Service pattern and allows independent scaling, deployment, and failure isolation.

**2. Type-safe contract-first communication via gRPC + protobuf.**
All inter-service communication is defined through `.proto` files shared between the gateway and microservices. The protobuf schema enforces type-safety across language boundaries (TypeScript ↔ Java):

```protobuf
// gateway/src/player/proto/player.proto
service PlayerService {
  rpc GetPlayerById(GetPlayerByIdRequest) returns (PlayerResponse);
  rpc UpdatePlayer(UpdatePlayerRequest) returns (UpdatePlayerResponse);
  rpc DeletePlayer(DeletePlayerRequest) returns (DeletePlayerResponse);
}

message Player {
  int64 id = 1;
  int64 user_id = 2;
  string name = 4;
  int32 gold = 6;
  int32 level = 7;
}
```

**3. Consistent gRPC → HTTP error mapping at the gateway.**
All gRPC errors are translated to standard HTTP status codes in a single place (`GrpcStatusCode.grpcToHttp`), providing a uniform error API to clients:

```typescript
// gateway/src/common/grpc/grpc.status.code.ts
export class GrpcStatusCode {
    static grpcToHttp(grpcCode: number): number {
        switch (grpcCode) {
            case GrpcStatus.INVALID_ARGUMENT: return HttpStatus.BAD_REQUEST;
            case GrpcStatus.NOT_FOUND: return HttpStatus.NOT_FOUND;
            case GrpcStatus.ALREADY_EXISTS: return HttpStatus.CONFLICT;
            case GrpcStatus.UNAUTHENTICATED: return HttpStatus.UNAUTHORIZED;
            case GrpcStatus.PERMISSION_DENIED: return HttpStatus.FORBIDDEN;
            default: return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }
}
```

**4. Global JWT authentication middleware with cookie-based token storage.**
The `AuthMiddleware` applies to all routes except `/auth/*`, ensuring every request is authenticated. Cookies are set with `httpOnly`, `secure`, and `sameSite:none` for security:

```typescript
// gateway/src/auth/auth.middleware.ts
@Injectable()
export class AuthMiddleware implements NestMiddleware {
    use(req: any, res: any, next: (error?: any) => void) {
        if(!req.cookies["auth_jwt"])
            throw new UnauthorizedException('No existe token de autenticación');

        const decodedToken = jwt.verify(token, process.env.JWT_SECRET as string);
        req.user = decodedToken;
        next();
    }
}
```

**5. Multi-stage Docker builds for small production images.**
Both the gateway and microservices use multi-stage builds to minimize final image size. The microservice Dockerfiles compile with Maven/Corretto and copy only the JAR:

```dockerfile
FROM maven:3.9.15-amazoncorretto-17 AS build
WORKDIR /app
COPY . .
RUN mvn clean package -DskipTests

FROM amazoncorretto:17-al2-native-headless
WORKDIR /app
COPY --from=build /app/target/auth.jar .
CMD ["java", "-jar", "auth.jar"]
```

**6. Spring Data JPA with parameterized queries prevents SQL injection.**
All database queries use JPA's parameter binding (`:param` syntax) rather than string concatenation:

```java
// PlayerServiceImpl.java
@Query("SELECT p FROM PlayerEntity p " +
       "WHERE (:alive IS NULL OR p.alive = :alive) " +
       "ORDER BY p.level DESC")
List<PlayerEntity> findTopPlayers(@Param("alive") Boolean alive, Pageable pageable);
```

---

### 7.2 Weaknesses

**1. No ownership validation in any controller — critical authorization gap.**
The most significant architectural weakness: **no gateway controller validates that the authenticated user owns the player resource they are accessing or modifying**. Authentication proves only that a user is logged in; it does not authorize them to act on any specific player. Every controller method that accepts a `playerId` (from URL params or request body) operates on that player without consulting `req.user`.

Example of the pattern used everywhere (missing ownership check):

```typescript
// gateway/src/player/controller/player.controller.ts:101
@Post('update')
async updatePlayer(
    @Body() dto: UpdatePlayerRequestDTO,
    @Res({ passthrough: true }) response: Response
) {
    // req.user IS NEVER READ — any user can update any player
    const request = PlayerMapper.toUpdatePlayerRequest(dto);
    const observable = this.playerService.UpdatePlayer(request);
    // ...
}
```

The `UpdatePlayerRequestDTO` even allows setting arbitrary values like gold, level, and stat bonuses:

```typescript
// gateway/src/player/dto/update-player-request.dto.ts
export interface UpdatePlayerRequestDTO {
    playerId: number;
    name?: string;
    gold?: number;
    level?: number;
    experience?: number;
    freeStatPoints?: number;
    hpBonus?: number;
    atkBonus?: number;
    // ...
}
```

**2. Microservices trust the gateway implicitly — no defense in depth.**
No microservice performs any authorization checks. The gateway never forwards the authenticated `userId` or JWT to microservices, so they have no mechanism to enforce ownership even if they wanted to. An attacker who bypasses the gateway (e.g., by reaching a microservice directly on its gRPC port) can perform any operation on any data.

**3. Non-atomic distributed operations across services.**
The combat reward flow calls three separate gRPC services sequentially with no distributed transaction or compensating action:

```java
// CombatServiceGrpcImpl.java:94-97
loot = lootStubClientServiceGrpc.roll(enemyGrpc);                              // → LootService
inventoryStubClientServiceGrpc.addItemToInventory(playerId, loot.getItemId()); // → InventoryService
playerStubClientServiceGrpc.updatePlayerData(playerId, ...);                   // → PlayerService
```

If the last call fails, the item has already been added to inventory but gold and experience are lost — partial state update with no rollback.

**4. No input validation on any gateway endpoint.**
The `package.json` does not include `class-validator` or `class-transformer`. All DTOs are plain TypeScript interfaces without validation decorators. Route parameters use the `any` type, bypassing all type safety:

```typescript
// Every controller uses this pattern:
@Get(':id')
async getPlayerById(@Param() params: any, ...) { ... }

// Instead of typed alternatives like:
@Get(':id')
async getPlayerById(@Param('id', ParseIntPipe) id: number, ...) { ... }
```

This means invalid, missing, or malformed data passes through to the microservice over gRPC before being rejected.

**5. Uncaught exceptions in multiple gRPC service implementations.**
Several microservice RPC methods lack any try-catch block. Any runtime exception (database failure, parsing error, etc.) propagates unhandled:

```java
// CombatHistoryServiceGrpcImpl.java — no try-catch in any method
@Override
public void getCombatHistoryByPlayerId(GetCombatHistoryByPlayerIdRequest request,
                                        StreamObserver<GetCombatHistoryByPlayerIdResponse> responseObserver) {
    Long playerId = request.getPlayerId();  // NPE if null
    List<CombatHistoryEntity> history = combatHistoryService.findByPlayerId(playerId);
    // ...
}
```

**6. Race conditions in inventory operations.**
The `equipItem` method has a check-then-act race: two concurrent requests can both find no equipped item in a slot, resulting in both items being equipped simultaneously:

```java
// PlayerInventoryItemServiceImpl.java:67-91
public void equipItem(Long inventoryItemId, int playerLevel) {
    PlayerInventoryItemEntity itemEntity = repository.findById(inventoryItemId)
        .orElseThrow(...);
    // TOCTOU race: between this check...
    PlayerInventoryItemEntity existingEquipped = repository
        .findByPlayerIdAndSlotAndEquippedTrue(playerId, itemSlot);
    if (existingEquipped != null) {
        unequipItem(existingEquipped.getId());  // ...and this unequip
    }
    itemEntity.setEquipped(true);
    repository.save(itemEntity);  // ...and this save, another request can also save
}
```

**7. Weak JWT secret and missing production hardening.**
The `.env-template` files contain `JWT_SECRET=mega-super-private-key`, a weak, hardcoded placeholder. If deployed with this value, any attacker can forge valid JWTs. There is also no rate limiting on auth endpoints, leaving them vulnerable to brute-force attacks.

**8. Missing `markPlayerAsDead` call in combat flow.**
The combat system has a `wasFatal` flag, a `FatalCombatReplayEntity` for storing death replays, and a `markPlayerAsDead` RPC on PlayerService — but the combat flow never calls `markPlayerAsDead` when the player loses. Players never actually die:

```java
// CombatServiceGrpcImpl.java:87-99
if (combat.getWasFatal()) {
    // Saves replay but never calls playerStub.markPlayerAsDead(playerId)!
    fatalCombatReplayService.save(FatalCombatReplayEntity.builder()
        .combatHistory(combatHistoryEntity)
        .turnLog(objectMapper.writeValueAsString(turns)).build());
}
```

**9. Inconsistent package naming in ClassService.**
The ClassService uses `com.example.demo` instead of `com.chocolatada.<service>`, breaking the naming convention used by all other services:

- AuthService: `com.chocolatada.auth`
- PlayerService: `com.chocolatada.player`
- **ClassService: `com.example.demo`** (deviates from standard)

---

## 8. Identified Bugs

### 8.1 Null loot crash on fatal combat (High severity)

**File**: `gateway/src/combat/mapper/combat.mapper.ts:48`
**Issue**: When `combat.wasFatal` is `true`, the `loot` field in the gRPC response is set to a default empty `LootGrpc` (gold=0, exp=0, no itemId). The mapper accesses `response.loot.itemId?.toNumber()` with optional chaining on `itemId`, but `response.loot` itself can be null. This crashes the controller when a player dies.

```typescript
// combat.mapper.ts:48 — access to loot on fatal combat crashes
static toProcessCombatResponseDTO(response: any): ProcessCombatResponseDTO {
    return {
        // ...
        loot: response.loot.itemId
            ? { ... }
            : null
        //     ^^ response.loot is null when wasFatal=true → crash
    };
}
```

The root cause is in `CombatServiceGrpcImpl.java:82-85` where `loot` is initialized only in one branch:

```java
LootGrpc loot = LootGrpc.newBuilder().setGold(0).setExperience(0).build();  // line 82
// ...
if (combat.getWasFatal()) {
    // loot is never reassigned — stays as the default builder object
} else {
    loot = lootStubClientServiceGrpc.roll(enemyGrpc);  // loot is a real rolled object
}
```

The `loot` variable has type `LootGrpc` which is an object, but the mapper may receive `null` or an unexpected structure due to protobuf serialization.

### 8.2 Stamina logic bug in combat engine (High severity)

**File**: `microservices/combat/src/main/java/.../domain/impl/CombatServiceImpl.java:121`
**Issue**: The stamina cost check always evaluates to `false` for non-negative stamina values:

```java
// Current (buggy):
if (source.getStamina() < 0) {
    // never reached because stamina starts at a positive value
    // and is decremented, not checked before the action
}

// What was intended:
if (source.getStamina() < Formula.calculateStaminaCost(source)) {
    // insufficient stamina — use default/minimal action instead
}
```

This causes stamina to go negative during combat, and the system never detects when an entity is too exhausted to act.

### 8.3 Stamina overflow check uses wrong field (High severity)

**File**: `microservices/combat/src/main/java/.../domain/impl/CombatServiceImpl.java` (around line 100,112)
**Issue**: Hit chance and crit chance use strict less-than (`<`) for probability checks against `Random.nextFloat()` which returns `[0.0, 1.0)`. If a stat sheet configures 100% crit rate (critChance = 1.0), a roll of exactly 1.0 (which is impossible since `nextFloat()` max is ~0.99999994) would cause at most a 1-in-16-million miss. This is a minor edge case, but using `<=` would be mathematically correct.

### 8.4 Corrupted `findById` semantic in Tower service (High severity)

**File**: `microservices/tower/src/main/java/.../repository/ITowerPlayerProgressRepository.java:12-17`
**Issue**: The JPQL query overrides Spring Data's standard `findById(Long)` method, changing its semantic from "find by primary key" to "find by playerId":

```java
public interface ITowerPlayerProgressRepository extends JpaRepository<TowerPlayerProgressEntity, Long> {
    // Overrides standard findById(Long id) — now queries by playerId instead of PK
    @Query("SELECT tpp FROM TowerPlayerProgressEntity tpp JOIN FETCH tpp.tower WHERE tpp.playerId = :playerId")
    Optional<TowerPlayerProgressEntity> findById(@Param("playerId") Long playerId);
}
```

Any caller relying on the standard `findById(pk)` behavior will get unexpected results. The method should be renamed to `findByPlayerId`.

### 8.5 Overly restrictive password validation (Medium severity)

**File**: `microservices/auth/src/main/java/.../validator/UserValidator.java:29`
**Issue**: The password regex `^[a-zA-Z0-9]+$` rejects special characters, spaces, and non-ASCII characters, reducing password strength:

```java
public class UserValidator {
    private static final String PASSWORD_PATTERN = "^[a-zA-Z0-9]+$";

    public void validatePassword(String password) {
        if (!password.matches(PASSWORD_PATTERN)) {  // also not using compiled Pattern
            throw new InvalidUserDataException("Contraseña inválida: solo se permiten caracteres alfanuméricos");
        }
    }
}
```

### 8.6 Missing try-catch in CombatHistory service (High severity)

**File**: `microservices/combat/src/main/java/.../service/grpc/CombatHistoryServiceGrpcImpl.java` (all methods)
**Issue**: None of the three RPC methods have any try-catch block:

```java
@Override
public void getCombatHistoryByPlayerId(GetCombatHistoryByPlayerIdRequest request,
                                        StreamObserver<GetCombatHistoryByPlayerIdResponse> responseObserver) {
    // No try-catch — any exception propagates unhandled
    Long playerId = request.getPlayerId();  // NullPointerException if null
    List<CombatHistoryEntity> history = combatHistoryService.findByPlayerId(playerId);
    // ...
}
```

### 8.7 Unhandled bootstrap rejection (Medium severity)

**File**: `gateway/src/main.ts:24`
**Issue**: The `bootstrap()` call has no `.catch()` handler:

```typescript
bootstrap();
// If NestFactory.create() fails, the rejection is unhandled
// Should be:
// bootstrap().catch((err) => { console.error(err); process.exit(1); });
```

### 8.8 Unused import in combat mapper (Low severity)

**File**: `gateway/src/combat/mapper/combat.mapper.ts:1`
**Issue**: `Long` is imported from `@grpc/proto-loader` but never used:

```typescript
import { Long } from "@grpc/proto-loader";  // unused
```

---

## 9. Ownership & Request Consistency Analysis

### 9.1 The Core Problem

The backend has a **complete absence of authorization at the request level**. Authentication (verifying the user is who they claim to be via JWT) works correctly, but **authorization** (verifying the user is allowed to perform the requested action on the specific resource) is **never implemented**.

The JWT payload contains the authenticated user's identity:

```typescript
// JwtTokenProvider.java generates:
{ "userId": 123, "email": "user@example.com", "type": "ACCESS" }
```

The middleware decodes this and attaches it to `req.user`:

```typescript
// auth.middleware.ts
req.user = decodedToken;  // contains { userId, email, type }
```

But **no controller ever reads `req.user.userId` to validate ownership**. Every endpoint that accepts a `playerId` does so directly from request parameters or body, without cross-referencing the authenticated user.

### 9.2 Full Inventory of Affected Endpoints

| # | Endpoint | Method | File | What an attacker can do |
|---|---|---|---|---|
| 1 | `GET /player/:id` | GET | `player.controller.ts:22` | Read any player's full profile (stats, level, class, gold) |
| 2 | `POST /player/update` | POST | `player.controller.ts:101` | Modify any player's gold, level, stats, name |
| 3 | `POST /player/delete` | POST | `player.controller.ts:123` | Delete any player character |
| 4 | `GET /inventory/player/:playerId` | GET | `inventory.controller.ts:24` | View any player's full inventory |
| 5 | `GET /inventory/player/equipped-items/:playerId` | GET | `inventory.controller.ts:51` | View any player's equipped gear |
| 6 | `POST /inventory/player/add-item` | POST | `inventory.controller.ts:78` | Give any item to any player |
| 7 | `POST /inventory/player/remove-item` | POST | `inventory.controller.ts:106` | Delete any player's item by ID |
| 8 | `POST /inventory/player/equip-item` | POST | `inventory.controller.ts:133` | Equip items on any player |
| 9 | `POST /inventory/player/unequip-item` | POST | `inventory.controller.ts:161` | Unequip items from any player |
| 10 | `GET /inventory/player/equipment-stat-bonus/:playerId` | GET | `inventory.controller.ts:188` | View any player's stat bonuses |
| 11 | `POST /combat/process` | POST | `combat.controller.ts:23` | Force any player into combat (potentially killing them) |
| 12 | `GET /combat-history/by-player/:id` | GET | `combat-history.controller.ts:20` | View any player's combat history |
| 13 | `GET /combat-history/win-count/:playerId` | GET | `combat-history.controller.ts:70` | View any player's win/loss record |
| 14 | `POST /tower-player-progress/register` | POST | `tower-player-progress.controller.ts:47` | Overwrite any player's tower progress |
| 15 | `GET /tower-player-progress/:playerId` | GET | `tower-player-progress.controller.ts:21` | View any player's tower progress |
| 16 | `GET /fatal-combat-replay/:id` | GET | `fatal-combat-replay.controller.ts:20` | View any player's death replay |

**16 out of 16 mutating or player-specific endpoints lack authorization.**

### 9.3 Why This Happens — Root Cause Analysis

**1. The `userId` field exists on the Player entity but is never checked.**

The Player proto message includes `user_id`:

```protobuf
message Player {
  int64 id = 1;
  int64 user_id = 2;  // <-- This field links a player to a user
  // ...
}
```

The gateway's `getPlayerByUserId` endpoint correctly uses `req.user.userId`:

```typescript
// player.controller.ts:48 — this endpoint works correctly
@Get('user')
async getPlayerByUserId(@Req() req: any, ...) {
    const request = { userId: req.user.userId };  // <-- Correct: uses authenticated user
    const data = await firstValueFrom(this.playerService.GetPlayerByUserId(request));
    // ...
}
```

But the equivalent logic is never applied to endpoints that accept an arbitrary `playerId`.

**2. The remove/equip/unequip inventory endpoints lack a `playerId` entirely.**

```typescript
// gateway/src/inventory/dto/inventory/remove-item-from-inventory-request.dto.ts
export interface RemoveItemFromInventoryRequestDTO {
    inventoryItemId: number;  // No playerId field!
}
```

Without a `playerId`, the gateway cannot even verify ownership at the controller level (it would have to look up which player owns the inventory item first).

**3. No gRPC metadata carries the authenticated user identity.**

The gateway creates gRPC clients without any interceptor that would forward user context:

```typescript
// auth.module.ts — no metadata forwarding
ClientsModule.register([{
    name: 'AUTH_PACKAGE',
    transport: Transport.GRPC,
    options: {
        url: 'auth:9090',
        package: 'Auth',
        protoPath: './src/auth/proto/user.proto',
    }
}])
```

Microservices have no way to know which user initiated the request, so they cannot enforce authorization even if they wanted to.

**4. The combat endpoint can be weaponized against other players.**

```typescript
// combat.controller.ts:23-35
@Post('process')
async processCombat(@Body() dto: ProcessCombatDTO, ...) {
    const request: ProcessCombatRequest = {
        playerId: dto.playerId,  // <-- Arbitrary playerId from request body
        enemyId: dto.enemyId,
    };
    const observable = this.combatService.ProcessCombat(request);
    // ...
}
```

An attacker can send `{ "playerId": 5, "enemyId": 99 }` to force a high-level enemy onto another player's character. If the combat is fatal, the victim's character is effectively killed (though the `markPlayerAsDead` bug means they survive with a replay saved).

### 9.4 Microservice-Level Authorization Gap

Even if the gateway were somehow compromised, the microservices provide **no defense in depth**. Every microservice gRPC implementation accepts a `playerId` or `inventoryItemId` from the request and performs the operation without any authorization check:

```java
// PlayerServiceGrpcImpl.java — no authorization in any method
@Override
public void updatePlayer(UpdatePlayerRequest request, StreamObserver<UpdatePlayerResponse> responseObserver) {
    // Never checks: "does the caller own this player?"
    Long playerId = request.getPlayerId();
    PlayerUpdateDTO updateDTO = PlayerMapper.toPlayerUpdateDTO(request.getUpdates());
    playerService.update(playerId, updateDTO);  // Updates blindly
}
```

```java
// PlayerInventoryItemServiceGrpcImpl.java — no authorization
@Override
public void addItemToInventory(AddItemToInventoryRequest request,
                                StreamObserver<AddItemToInventoryResponse> responseObserver) {
    // Never checks: "does the caller own this inventory?"
    Long playerId = request.getPlayerId();
    Long itemId = request.getItemId();
    playerInventoryItemService.addItem(playerId, itemId);  // Adds blindly
}
```

### 9.5 Fix Strategy

The fix must be applied at **both** the gateway and microservice layers for proper defense in depth:

**Gateway layer (immediate fix):**
For every endpoint that accepts a `playerId`:
1. Use the player's `GetPlayerByUserId` RPC to look up the player associated with the authenticated user (`req.user.userId`).
2. Compare the requested `playerId` against the authenticated user's player ID.
3. Return `403 Forbidden` if they don't match.

Example pattern:

```typescript
// Before (no check):
@Post('player/update')
async updatePlayer(@Body() dto: UpdatePlayerRequestDTO, ...) {
    const observable = this.playerService.UpdatePlayer({ ...dto });
    // ...
}

// After (with ownership check):
@Post('player/update')
async updatePlayer(@Body() dto: UpdatePlayerRequestDTO,
                   @Req() req: any,
                   @Res({ passthrough: true }) response: Response) {
    // 1. Look up the authenticated user's player
    const userPlayer = await firstValueFrom(
        this.playerService.GetPlayerByUserId({ userId: req.user.userId })
    );

    // 2. Verify ownership
    if (userPlayer.player.id !== dto.playerId) {
        response.status(403);
        return { "code": 403, "details": "No tienes permiso para modificar este jugador" };
    }

    // 3. Proceed with the operation
    const observable = this.playerService.UpdatePlayer({ ...dto });
    // ...
}
```

**Microservice layer (defense in depth):**
1. Add a `userId` field to every gRPC request message that involves player-specific operations.
2. In each microservice implementation, verify that the player belongs to the provided `userId` before performing the operation.
3. The gateway would populate this field from `req.user.userId` for every gRPC call.

### 9.6 Summary of Risk

The authorization gap creates a **confused deputy problem**: the gateway authenticates users (proving who they are) but never authorizes their actions (verifying what they are allowed to do). A malicious authenticated user can:

- Read any player's private data (stats, inventory, combat history, tower progress)
- Modify any player's gold, level, stats, and equipped items
- Delete any player character
- Force any player into combat with any enemy
- Register false tower progress for any player
- Steal items from any player's inventory

This is the single most critical issue in the backend and should be addressed before any production deployment.
