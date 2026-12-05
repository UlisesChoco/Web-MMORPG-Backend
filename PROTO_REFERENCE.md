# Proto File Reference — Web-MMORPG-Backend

> Proto files live in two locations, kept in sync:
> - **Gateway**: `gateway/src/<service>/proto/*.proto`
> - **Microservices**: `microservices/<service>/src/main/proto/*.proto`

## 1. Auth (`package Auth`)

**File**: `auth/proto/user.proto`  
**Java package**: `com.chocolatada.auth.grpc`  
**Outer class**: `UserProto`

### Enums

| Enum | Values |
|---|---|
| `UserStatus` | `PENDING = 0`, `ACTIVE = 1`, `BANNED = 2` |

### Messages

| Message | Field | Type | Number |
|---|---|---|---|
| `User` | `id` | `int64` | 1 |
| | `email` | `string` | 2 |
| | `password` | `string` | 3 |
| | `status` | `UserStatus` | 4 |
| | `created_at` | `google.protobuf.Timestamp` | 5 |
| `RegisterUserRequest` | `email` | `string` | 1 |
| | `password` | `string` | 2 |
| `RegisterUserResponse` | `message` | `string` | 1 |
| `LoginUserRequest` | `email` | `string` | 1 |
| | `password` | `string` | 2 |
| `LoginUserResponse` | `message` | `string` | 1 |
| | `jwt` | `string` | 2 |

### Service

```protobuf
service UserService {
  rpc RegisterUser(RegisterUserRequest) returns (RegisterUserResponse);
  rpc LoginUser(LoginUserRequest) returns (LoginUserResponse);
}
```

---

## 2. Player (`package Player`)

**File**: `player/proto/player.proto`  
**Java package**: `com.chocolatada.player.grpc`  
**Outer class**: `PlayerProto`

### Messages

| Message | Field | Type | Number |
|---|---|---|---|
| `GetPlayerByIdRequest` | `player_id` | `int64` | 1 |
| `GetPlayerByUserIdRequest` | `user_id` | `int64` | 1 |
| `TopPlayersRequest` | `limit` | `int32` | 1 |
| | `alive` | `optional bool` | 2 |
| `UpdatePlayerRequest` | `player_id` | `int64` | 1 |
| | `updates` | `PlayerUpdateData` | 2 |
| `DeletePlayerRequest` | `player_id` | `int64` | 1 |
| `MarkPlayerAsDeadRequest` | `player_id` | `int64` | 1 |
| `PlayerResponse` | `player` | `Player` | 1 |
| `TopPlayersResponse` | `players` | `repeated PlayerSummary` | 1 |
| `UpdatePlayerResponse` | `message` | `string` | 1 |
| `DeletePlayerResponse` | `message` | `string` | 1 |
| `MarkPlayerAsDeadResponse` | `message` | `string` | 1 |

#### Player

| Field | Type | Number |
|---|---|---|
| `id` | `int64` | 1 |
| `user_id` | `int64` | 2 |
| `class_id` | `int64` | 3 |
| `name` | `string` | 4 |
| `alive` | `bool` | 5 |
| `gold` | `int32` | 6 |
| `level` | `int32` | 7 |
| `experience` | `int32` | 8 |
| `experience_limit` | `int32` | 9 |
| `free_stat_points` | `int32` | 10 |
| `hp_bonus` | `int32` | 11 |
| `atk_bonus` | `int32` | 12 |
| `def_bonus` | `int32` | 13 |
| `stamina_bonus` | `int32` | 14 |
| `accuracy_bonus` | `int32` | 15 |
| `evasion_bonus` | `int32` | 16 |

#### PlayerSummary

| Field | Type | Number |
|---|---|---|
| `name` | `string` | 1 |
| `level` | `int32` | 2 |

#### PlayerUpdateData

| Field | Type | Number |
|---|---|---|
| `name` | `optional string` | 1 |
| `gold` | `optional int32` | 2 |
| `level` | `optional int32` | 3 |
| `experience` | `optional int32` | 4 |
| `experience_limit` | `optional int32` | 5 |
| `free_stat_points` | `optional int32` | 6 |
| `hp_bonus` | `optional int32` | 7 |
| `atk_bonus` | `optional int32` | 8 |
| `def_bonus` | `optional int32` | 9 |
| `stamina_bonus` | `optional int32` | 10 |
| `accuracy_bonus` | `optional int32` | 11 |
| `evasion_bonus` | `optional int32` | 12 |

### Service

```protobuf
service PlayerService {
  rpc GetPlayerById(GetPlayerByIdRequest) returns (PlayerResponse);
  rpc GetPlayerByUserId(GetPlayerByUserIdRequest) returns (PlayerResponse);
  rpc GetTopPlayersByLevel(TopPlayersRequest) returns (TopPlayersResponse);
  rpc UpdatePlayer(UpdatePlayerRequest) returns (UpdatePlayerResponse);
  rpc DeletePlayer(DeletePlayerRequest) returns (DeletePlayerResponse);
  rpc MarkPlayerAsDead(MarkPlayerAsDeadRequest) returns (MarkPlayerAsDeadResponse);
}
```

---

## 3. World (`package World`)

**Java package**: `com.chocolatada.world.grpc`

### 3.1 Enemy (`world/proto/enemy.proto`)
**Outer class**: `EnemyProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `GetEnemyByIdRequest` | `enemy_id` | `int64` | 1 |
| `GetEnemyResponse` | `enemy` | `Enemy` | 1 |

#### Enemy

| Field | Type | Number |
|---|---|---|
| `id` | `int64` | 1 |
| `name` | `string` | 2 |
| `description` | `string` | 3 |
| `type` | `EnemyType` | 4 |
| `level` | `int32` | 5 |
| `experience` | `int32` | 6 |
| `gold` | `int32` | 7 |
| `crit_rate` | `float` | 8 |
| `crit_damage` | `float` | 9 |
| `hp` | `int32` | 10 |
| `atk` | `int32` | 11 |
| `def` | `int32` | 12 |
| `stamina` | `int32` | 13 |
| `accuracy` | `int32` | 14 |
| `evasion` | `int32` | 15 |

| Enum | Values |
|---|---|
| `EnemyType` | `ENEMY_TYPE_UNSPECIFIED = 0`, `NORMAL = 1`, `ELITE = 2`, `BOSS = 3`, `MINIBOSS = 4`, `LEGENDARY = 5` |

```protobuf
service EnemyService {
  rpc GetEnemyById(GetEnemyByIdRequest) returns (GetEnemyResponse);
}
```

### 3.2 Map (`world/proto/map.proto`)
**Outer class**: `MapProto`  
**Imports**: `enemy.proto`

| Message | Field | Type | Number |
|---|---|---|---|
| `Map` | `id` | `int64` | 1 |
| | `name` | `string` | 2 |
| | `description` | `string` | 3 |
| | `range_level` | `string` | 4 |
| `MapEnemy` | `id` | `int64` | 1 |
| | `name` | `string` | 2 |
| | `description` | `string` | 3 |
| | `gold` | `int32` | 4 |
| `GetMapByIdRequest` | `map_id` | `int64` | 1 |
| `GetMapResponse` | `map` | `Map` | 1 |
| `ListMapsRequest` | *(empty)* | | |
| `ListMapsResponse` | `maps` | `repeated Map` | 1 |
| `ListMapEnemiesRequest` | `map_id` | `int64` | 1 |
| `ListMapEnemiesResponse` | `pool` | `repeated MapEnemy` | 1 |
| `GetExpandedMapEnemyPoolRequest` | `map_id` | `int64` | 1 |
| `GetExpandedMapEnemyPoolResponse` | `enemies` | `repeated Enemy` | 1 |

```protobuf
service MapService {
  rpc GetMapById(GetMapByIdRequest) returns (GetMapResponse);
  rpc ListMaps(ListMapsRequest) returns (ListMapsResponse);
  rpc ListMapEnemies(ListMapEnemiesRequest) returns (ListMapEnemiesResponse);
  rpc GetExpandedMapEnemyPool(GetExpandedMapEnemyPoolRequest) returns (GetExpandedMapEnemyPoolResponse);
}
```

### 3.3 NPC (`world/proto/npc.proto`)
**Outer class**: `NPCProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `NPC` | `id` | `int64` | 1 |
| | `name` | `string` | 2 |
| | `description` | `string` | 3 |
| | `type` | `NPCType` | 4 |
| `GetNPCByIdRequest` | `npc_id` | `int64` | 1 |
| `GetNPCResponse` | `npc` | `NPC` | 1 |
| `ListNPCsRequest` | *(empty)* | | |
| `ListNPCsResponse` | `npcs` | `repeated NPC` | 1 |

| Enum | Values |
|---|---|
| `NPCType` | `NPC_TYPE_UNSPECIFIED = 0`, `MERCHANT = 1`, `QUEST_GIVER = 2`, `TRAINER = 3`, `BANKER = 4`, `BLACKSMITH = 5` |

```protobuf
service NPCService {
  rpc GetNPCById(GetNPCByIdRequest) returns (GetNPCResponse);
  rpc ListNPCs(ListNPCsRequest) returns (ListNPCsResponse);
}
```

### 3.4 NPC Item (`world/proto/npc_item.proto`)
**Outer class**: `NPCItemProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `NPCItem` | `id` | `int64` | 1 |
| | `item_id` | `int64` | 2 |
| | `price` | `int32` | 3 |
| `ListNPCVendorItemsRequest` | `npc_id` | `int64` | 1 |
| `ListNPCVendorItemsResponse` | `items` | `repeated NPCItem` | 1 |

```protobuf
service NPCItemService {
  rpc ListNPCVendorItems(ListNPCVendorItemsRequest) returns (ListNPCVendorItemsResponse);
}
```

---

## 4. Inventory (`package Inventory`)

**Java package**: `com.chocolatada.inventory.grpc`

### 4.1 Shared (`inventory/proto/util.proto`)
**Outer class**: `UtilProto`

#### Item

| Field | Type | Number |
|---|---|---|
| `inventory_item_id` | `int64` | 1 |
| `name` | `string` | 2 |
| `description` | `string` | 3 |
| `gold` | `int64` | 4 |
| `required_level` | `int64` | 5 |
| `type` | `ItemType` | 6 |
| `slot` | `SlotType` | 7 |
| `hp_bonus` | `int64` | 8 |
| `atk_bonus` | `int64` | 9 |
| `def_bonus` | `int64` | 10 |
| `stamina_bonus` | `int64` | 11 |
| `accuracy_bonus` | `int64` | 12 |
| `evasion_bonus` | `int64` | 13 |
| `crit_rate_bonus` | `float` | 14 |
| `crit_damage_bonus` | `float` | 15 |
| `equipped` | `bool` | 16 |

| Enum | Values |
|---|---|
| `ItemType` | `ITEM_TYPE_UNSPECIFIED = 0`, `WEAPON = 1`, `ARMOR = 2` |
| `SlotType` | `SLOT_TYPE_UNSPECIFIED = 0`, `HEAD = 1`, `CHEST = 2`, `LEGS = 3`, `FEET = 4`, `HANDS = 5`, `MAIN_HAND = 6`, `OFF_HAND = 7`, `RING = 8`, `NECKLACE = 9` |

### 4.2 Inventory Service (`inventory/proto/inventory.proto`)
**Outer class**: `InventoryServiceProto`  
**Imports**: `util.proto`

| Message | Field | Type | Number |
|---|---|---|---|
| `GetPlayerInventoryRequest` | `player_id` | `int64` | 1 |
| `GetPlayerInventoryResponse` | `message` | `string` | 1 |
| | `items` | `repeated Item` | 2 |
| `GetEquippedItemsRequest` | `player_id` | `int64` | 1 |
| `GetEquippedItemsResponse` | `message` | `string` | 1 |
| | `items` | `repeated Item` | 2 |
| `AddItemToInventoryRequest` | `player_id` | `int64` | 1 |
| | `item_id` | `int64` | 2 |
| `AddItemToInventoryResponse` | `message` | `string` | 1 |
| | `inventory_item_id` | `int64` | 2 |
| `RemoveItemFromInventoryRequest` | `inventory_item_id` | `int64` | 1 |
| `RemoveItemFromInventoryResponse` | `message` | `string` | 1 |
| `EquipItemRequest` | `inventory_item_id` | `int64` | 1 |
| | `player_level` | `int64` | 2 |
| `EquipItemResponse` | `message` | `string` | 1 |
| `UnequipItemRequest` | `inventory_item_id` | `int64` | 1 |
| `UnequipItemResponse` | `message` | `string` | 1 |
| `GetEquipmentStatBonusRequest` | `player_id` | `int64` | 1 |
| `GetEquipmentStatBonusResponse` | `hp` | `int32` | 1 |
| | `atk` | `int32` | 2 |
| | `def` | `int32` | 3 |
| | `stamina` | `int32` | 4 |
| | `accuracy` | `int32` | 5 |
| | `evasion` | `int32` | 6 |
| | `crit_rate` | `float` | 7 |
| | `crit_damage` | `float` | 8 |

```protobuf
service InventoryService {
  rpc GetPlayerInventory(GetPlayerInventoryRequest) returns (GetPlayerInventoryResponse);
  rpc GetEquippedItems(GetEquippedItemsRequest) returns (GetEquippedItemsResponse);
  rpc AddItemToInventory(AddItemToInventoryRequest) returns (AddItemToInventoryResponse);
  rpc RemoveItemFromInventory(RemoveItemFromInventoryRequest) returns (RemoveItemFromInventoryResponse);
  rpc EquipItem(EquipItemRequest) returns (EquipItemResponse);
  rpc UnequipItem(UnequipItemRequest) returns (UnequipItemResponse);
  rpc GetEquipmentStatBonus(GetEquipmentStatBonusRequest) returns (GetEquipmentStatBonusResponse);
}
```

### 4.3 Item Service (`inventory/proto/item.proto`)
**Outer class**: `ItemServiceProto`  
**Imports**: `util.proto`

| Message | Field | Type | Number |
|---|---|---|---|
| `GetItemsByRequiredLevelRequest` | `required_level` | `int64` | 1 |
| | `only_higher_than` | `bool` | 2 |
| `GetItemsByRequiredLevelResponse` | `message` | `string` | 1 |
| | `items` | `repeated Item` | 2 |
| `GetItemsByRequiredLevelAndSlotRequest` | `required_level` | `int64` | 1 |
| | `only_higher_than` | `bool` | 2 |
| | `slot` | `SlotType` | 3 |
| `GetItemsByRequiredLevelAndSlotResponse` | `message` | `string` | 1 |
| | `items` | `repeated Item` | 2 |

```protobuf
service ItemService {
  rpc GetItemsByRequiredLevel(GetItemsByRequiredLevelRequest) returns (GetItemsByRequiredLevelResponse);
  rpc GetItemsByRequiredLevelAndSlot(GetItemsByRequiredLevelAndSlotRequest) returns (GetItemsByRequiredLevelAndSlotResponse);
}
```

---

## 5. Combat (`package Combat`)

**Java package**: `com.chocolatada.combat.grpc`

### 5.1 Combat (`combat/proto/combat.proto`)
**Outer class**: `CombatProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `ProcessCombatRequest` | `player_id` | `int64` | 1 |
| | `enemy_id` | `int64` | 2 |
| `ProcessCombatResponse` | `combat_id` | `int64` | 1 |
| | `was_fatal` | `bool` | 2 |
| | `total_turns` | `int32` | 3 |
| | `turns` | `repeated CombatTurnGrpc` | 4 |
| | `loot` | `LootGrpc` | 5 |
| `CombatTurnGrpc` | `turn_number` | `int32` | 1 |
| | `player_action` | `ActionGrpc` | 2 |
| | `enemy_action` | `ActionGrpc` | 3 |
| | `player_state_after` | `StateGrpc` | 4 |
| | `enemy_state_after` | `StateGrpc` | 5 |
| `ActionGrpc` | `turn_action` | `TurnActionGrpc` | 1 |
| | `turn_result` | `TurnResultGrpc` | 2 |
| | `damage` | `int64` | 3 |
| | `critical` | `bool` | 4 |
| `StateGrpc` | `hp` | `int64` | 1 |
| | `stamina` | `int64` | 2 |
| | `accuracy` | `int64` | 3 |
| | `evasion` | `int64` | 4 |
| `LootGrpc` | `gold` | `int32` | 1 |
| | `experience` | `int32` | 2 |
| | `item_id` | `optional int64` | 3 |

| Enum | Values |
|---|---|
| `TurnActionGrpc` | `TURN_ACTION_UNSPECIFIED = 0`, `BASIC_ATTACK = 1` |
| `TurnResultGrpc` | `TURN_RESULT_UNSPECIFIED = 0`, `HIT = 1`, `MISS = 2`, `CRITICAL_HIT = 3`, `DODGE = 4` |

```protobuf
service CombatService {
  rpc ProcessCombat(ProcessCombatRequest) returns (ProcessCombatResponse);
}
```

### 5.2 Combat History (`combat/proto/combat_history.proto`)
**Outer class**: `CombatHistoryProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `GetCombatHistoryByPlayerRequest` | `player_id` | `int64` | 1 |
| `GetCombatHistoryByPlayerResponse` | `combats` | `repeated CombatHistory` | 1 |
| `CombatHistory` | `enemy_id` | `int64` | 1 |
| | `was_fatal` | `bool` | 2 |
| | `date` | `string` | 3 |
| | `total_turns` | `int32` | 4 |
| `GetRecentCombatsRequest` | `limit` | `int32` | 1 |
| `GetRecentCombatsResponse` | `combats` | `repeated CombatHistory` | 1 |
| `GetPlayerWinCountRequest` | `player_id` | `int64` | 1 |
| `GetPlayerWinCountResponse` | `win_count` | `int64` | 1 |

```protobuf
service CombatHistoryService {
  rpc GetCombatHistoryByPlayer(GetCombatHistoryByPlayerRequest) returns (GetCombatHistoryByPlayerResponse);
  rpc GetRecentCombats(GetRecentCombatsRequest) returns (GetRecentCombatsResponse);
  rpc GetPlayerWinCount(GetPlayerWinCountRequest) returns (GetPlayerWinCountResponse);
}
```

### 5.3 Fatal Combat Replay (`combat/proto/fatal_combat_replay.proto`)
**Outer class**: `FatalCombatReplayProto`  
**Imports**: `combat.proto`

| Message | Field | Type | Number |
|---|---|---|---|
| `GetFatalCombatReplayRequest` | `combat_id` | `string` | 1 |
| `GetFatalCombatReplayResponse` | `turns` | `repeated CombatTurnGrpc` | 1 |
| `GetRecentFatalitiesRequest` | `limit` | `int32` | 1 |
| `GetRecentFatalitiesResponse` | `fatalities` | `repeated FatalityEntry` | 1 |
| `FatalityEntry` | `player_id` | `int64` | 2 |
| | `enemy_id` | `int64` | 3 |
| | `date` | `string` | 4 |

```protobuf
service FatalCombatReplayService {
  rpc GetFatalCombatReplay(GetFatalCombatReplayRequest) returns (GetFatalCombatReplayResponse);
  rpc GetRecentFatalities(GetRecentFatalitiesRequest) returns (GetRecentFatalitiesResponse);
}
```

---

## 6. Loot (`package Loot`)

**File**: `loot/proto/loot.proto`  
**Java package**: `com.chocolatada.loot.grpc`  
**Outer class**: `LootServiceProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `GetEnemyDropTableRequest` | `enemy_id` | `int32` | 1 |
| `GetEnemyDropTableResponse` | `drop_table` | `repeated LootItem` | 1 |
| `LootItem` | `item_id` | `int32` | 1 |
| | `drop_chance` | `float` | 3 |
| `RollEnemyLootRequest` | `enemy_id` | `int32` | 1 |
| `RollEnemyLootResponse` | `dropped` | `bool` | 1 |
| | `item_id` | `optional int64` | 2 |

```protobuf
service LootService {
  rpc GetEnemyDropTable(GetEnemyDropTableRequest) returns (GetEnemyDropTableResponse);
  rpc RollEnemyLoot(RollEnemyLootRequest) returns (RollEnemyLootResponse);
}
```

---

## 7. Tower (`package Tower`)

### 7.1 Tower (`tower/proto/tower.proto`)
**Java package**: `com.chocolatada.tower.grpc`  
**Outer class**: `TowerProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `GetTowerFloorRequest` | `floor` | `int64` | 1 |
| `GetTowerFloorResponse` | `tower` | `Tower` | 1 |
| `Tower` | `id` | `int64` | 1 |
| | `floor` | `int64` | 2 |
| | `level_range` | `string` | 3 |
| `ListTowerFloorsRequest` | *(empty)* | | |
| `ListTowerFloorsResponse` | `floors` | `repeated Tower` | 1 |

```protobuf
service TowerService {
  rpc GetTowerFloor(GetTowerFloorRequest) returns (GetTowerFloorResponse);
  rpc ListTowerFloors(ListTowerFloorsRequest) returns (ListTowerFloorsResponse);
}
```

### 7.2 Tower Player Progress (`tower/proto/tower_player_progress.proto`)
**Java package**: `com.chocolatada.tower_player_progress.grpc`  
**Outer class**: `TowerPlayerProgressProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `GetPlayerTowerProgressRequest` | `player_id` | `int64` | 1 |
| `GetPlayerTowerProgressResponse` | `progress` | `TowerPlayerProgress` | 1 |
| `TowerPlayerProgress` | `floor` | `int64` | 1 |
| | `level_range` | `string` | 2 |
| `RegisterPlayerTowerProgressRequest` | `tower_id` | `int64` | 1 |
| | `player_id` | `int64` | 2 |
| `RegisterPlayerTowerProgressResponse` | `message` | `string` | 1 |

```protobuf
service TowerPlayerProgressService {
  rpc GetPlayerTowerProgress(GetPlayerTowerProgressRequest) returns (GetPlayerTowerProgressResponse);
  rpc RegisterPlayerTowerProgress(RegisterPlayerTowerProgressRequest) returns (RegisterPlayerTowerProgressResponse);
}
```

### 7.3 Tower Enemy (`tower/proto/tower_enemy.proto`)
**Java package**: `com.chocolatada.tower_enemy.grpc`  
**Outer class**: `TowerPlayerProgressProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `ListTowerEnemiesRequest` | `tower_id` | `int64` | 1 |
| `ListTowerEnemiesResponse` | `enemies` | `repeated TowerEnemy` | 1 |
| `TowerEnemy` | `enemy_id` | `int64` | 1 |

```protobuf
service TowerEnemyService {
  rpc ListTowerEnemies(ListTowerEnemiesRequest) returns (ListTowerEnemiesResponse);
}
```

---

## 8. Class (`package Class`)

**Java package**: `com.example.demo.grpc` *(to be migrated to `com.chocolatada.class.grpc`)*

### 8.1 Player Class (`class/proto/player_class.proto`)
**Outer class**: `PlayerClassProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `GetClassByIdRequest` | `class_id` | `int64` | 1 |
| `GetClassByIdResponse` | `message` | `string` | 1 |
| | `data` | `ClassData` | 2 |
| `GetScaledClassStatsRequest` | `class_id` | `int64` | 1 |
| | `bonus` | `BonusStats` | 2 |
| | `level` | `int32` | 3 |
| `GetScaledClassStatsResponse` | `message` | `string` | 1 |
| | `scaled_stats` | `ScaledStats` | 2 |
| `ListClassesRequest` | *(empty)* | | |
| `ListClassesResponse` | `message` | `string` | 1 |
| | `classes` | `repeated ClassData` | 2 |

#### ClassData

| Field | Type | Number |
|---|---|---|
| `id` | `int64` | 1 |
| `name` | `string` | 2 |
| `description` | `string` | 3 |
| `crit_rate` | `float` | 4 |
| `crit_damage` | `float` | 5 |
| `hp` | `int32` | 6 |
| `atk` | `int32` | 7 |
| `def` | `int32` | 8 |
| `stamina` | `int32` | 9 |
| `accuracy` | `int32` | 10 |
| `evasion` | `int32` | 11 |

#### BonusStats

| Field | Type | Number |
|---|---|---|
| `hp` | `int32` | 1 |
| `atk` | `int32` | 2 |
| `def` | `int32` | 3 |
| `stamina` | `int32` | 4 |
| `accuracy` | `int32` | 5 |
| `evasion` | `int32` | 6 |

#### ScaledStats

| Field | Type | Number |
|---|---|---|
| `hp` | `int32` | 1 |
| `atk` | `int32` | 2 |
| `def` | `int32` | 3 |
| `stamina` | `int32` | 4 |
| `accuracy` | `int32` | 5 |
| `evasion` | `int32` | 6 |
| `crit_rate` | `float` | 7 |
| `crit_damage` | `float` | 8 |

```protobuf
service PlayerClassService {
  rpc GetClassById(GetClassByIdRequest) returns (GetClassByIdResponse);
  rpc GetScaledClassStats(GetScaledClassStatsRequest) returns (GetScaledClassStatsResponse);
  rpc ListClasses(ListClassesRequest) returns (ListClassesResponse);
}
```

### 8.2 Player Class Modifier (`class/proto/player_class_modifier.proto`)
**Outer class**: `PlayerClassModifierProto`

| Message | Field | Type | Number |
|---|---|---|---|
| `GetClassModifiersRequest` | `class_id` | `int64` | 1 |
| `GetClassModifiersResponse` | `message` | `string` | 1 |
| | `modifiers` | `ModifierData` | 2 |
| `ModifierData` | `id` | `int64` | 1 |
| | `crit_rate_modifier` | `float` | 2 |
| | `crit_damage_modifier` | `float` | 3 |
| | `hp_modifier` | `float` | 4 |
| | `atk_modifier` | `float` | 5 |
| | `def_modifier` | `float` | 6 |
| | `stamina_modifier` | `float` | 7 |
| | `accuracy_modifier` | `float` | 8 |
| | `evasion_modifier` | `float` | 9 |

```protobuf
service PlayerClassModifierService {
  rpc GetClassModifiers(GetClassModifiersRequest) returns (GetClassModifiersResponse);
}
```

---

## 9. Summary — All Services

| Package | Proto File(s) | Service(s) | Port |
|---|---|---|---|
| `Auth` | `user.proto` | `UserService` | 9090 |
| `Player` | `player.proto` | `PlayerService` | 9095 |
| `World` | `enemy.proto`, `map.proto`, `npc.proto`, `npc_item.proto` | `EnemyService`, `MapService`, `NPCService`, `NPCItemService` | 9097 |
| `Inventory` | `inventory.proto`, `item.proto`, `util.proto` | `InventoryService`, `ItemService` | 9093 |
| `Combat` | `combat.proto`, `combat_history.proto`, `fatal_combat_replay.proto` | `CombatService`, `CombatHistoryService`, `FatalCombatReplayService` | 9092 |
| `Loot` | `loot.proto` | `LootService` | 9094 |
| `Tower` | `tower.proto`, `tower_player_progress.proto`, `tower_enemy.proto` | `TowerService`, `TowerPlayerProgressService`, `TowerEnemyService` | 9096 |
| `Class` | `player_class.proto`, `player_class_modifier.proto` | `PlayerClassService`, `PlayerClassModifierService` | 9091 |
