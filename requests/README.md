# Requests HTTP del monolito

Esta carpeta contiene scripts `curl` para invocar y probar manualmente los endpoints HTTP de los ocho módulos del monolito Java.

Al agregar o cambiar un endpoint, mantén aquí —dentro de `requests/<modulo>/`— un archivo `.bat` por cada endpoint o funcionalidad HTTP expuesta. El nombre debe describir la acción, por ejemplo `login.bat`, `register.bat` o `list-classes.bat`. Los scripts deben reflejar el contrato vigente y la spec aprobada: método, ruta, parámetros, cuerpo, autenticación y códigos de respuesta relevantes.

Los módulos actualmente cubiertos son Auth, Class, Player, Inventory, World, Tower, Loot y Combat. Actualiza sus scripts junto con cualquier cambio aprobado de contrato.

## Uso

Los scripts usan `http://localhost:8080` por defecto. Para cambiarlo, define `API_BASE_URL`. Las rutas protegidas comparten el cookie jar `%TEMP%\web-mmorpg-cookies.txt`; ejecútalo primero con `requests\auth\login.bat`.

Registro y login requieren las variables `AUTH_EMAIL` y `AUTH_PASSWORD`. Para evitar guardar credenciales en el repositorio, defínelas en la consola antes de ejecutar los `.bat`, por ejemplo:

```bat
set "API_BASE_URL=http://localhost:8080"
set "AUTH_EMAIL=player@example.com"
set "AUTH_PASSWORD=Use-A-Local-Test-Password"
requests\auth\register.bat
requests\auth\login.bat
requests\class\list-classes.bat
requests\class\get-scaled-stats.bat 1 "hp=5&level=10"
requests\player\get-my-player.bat
```

También puedes usar estas instrucciones en PowerShell desde la raíz del proyecto:

```powershell
$env:API_BASE_URL = 'http://localhost:8080'
$env:AUTH_EMAIL = 'player@example.com'
$env:AUTH_PASSWORD = 'Use-A-Local-Test-Password'
.\requests\auth\login.bat
.\requests\player\get-my-player.bat
$env:PLAYER_CLASS_ID = '1'
$env:PLAYER_NAME = 'Aventurero'
.\requests\player\create-player.bat
.\requests\player\ranking.bat 1 50 true
```

`create-player.bat` toma `PLAYER_CLASS_ID` y `PLAYER_NAME` del entorno. `get-player.bat`, `rename-player.bat` y `allocate-stat-points.bat` reciben el `playerId` como primer argumento; para renombrar, define `PLAYER_NAME`. La asignación usa `PLAYER_HP_BONUS`, `PLAYER_ATK_BONUS`, `PLAYER_DEF_BONUS`, `PLAYER_STAMINA_BONUS`, `PLAYER_ACCURACY_BONUS` y `PLAYER_EVASION_BONUS` (si no se definen, valen cero). Al menos uno debe ser positivo y el personaje debe tener suficientes puntos libres.


## Inventory

Después de autenticarte y conocer el playerId, puedes consultar el inventario y el catálogo:

~~~powershell
.\requests\player\get-my-player.bat
.\requests\inventory\get-inventory.bat 1
.\requests\inventory\get-equipped-items.bat 1
.\requests\inventory\get-equipment-bonuses.bat 1
.\requests\inventory\list-items.bat 1 true
$env:ITEM_ID = '1'
.\requests\inventory\add-item.bat 1
~~~

get-inventory.bat, get-equipped-items.bat y get-equipment-bonuses.bat reciben playerId. add-item.bat recibe playerId y usa ITEM_ID del entorno. remove-item.bat, equip-item.bat y unequip-item.bat reciben playerId e inventoryItemId. list-items.bat recibe requiredLevel, onlyHigherThan (true o false) y, opcionalmente, un slot como MAIN_HAND o CHEST. Todos envían el cookie jar compartido.

## World

Las consultas de World son públicas y no requieren iniciar sesión:

~~~bat
requests\world\list-maps.bat
requests\world\get-map.bat 1
requests\world\get-map-enemies.bat 1
requests\world\get-map-enemies-expanded.bat 1
requests\world\get-enemy.bat 1
requests\world\list-npcs.bat
requests\world\get-npc.bat 1
requests\world\get-npc-items.bat 1
~~~

Los scripts requieren IDs de filas existentes. Los catálogos World están vacíos hasta que se incorporen datos fuente canónicos.

## Tower

Las rutas de Tower requieren un login previo y usan el cookie jar compartido. Los pisos 1–3 se cargan desde `tower/floors.yaml`; el YAML de relaciones con enemigos está vacío hasta que haya asociaciones canónicas.

~~~bat
requests\tower\list-floors.bat
requests\tower\get-floor.bat 1
requests\tower\get-enemies.bat 1
requests\tower\get-progress.bat 1
requests\tower\update-progress.bat 1 2
~~~

Los scripts de progreso reciben `playerId`; la actualización recibe además el número de piso y devuelve el máximo alcanzado.

Los scripts imprimen encabezados y cuerpo de la respuesta HTTP. `curl --fail-with-body` conserva el cuerpo también cuando el servidor responde con un código de error.

## Loot

La consulta de la tabla de drops requiere autenticación y usa el cookie jar compartido. Las tablas de Loot permanecen vacías hasta que existan IDs canónicos de enemigos/items y probabilidades válidas.

~~~bat
requests\loot\get-drop-table.bat 1
~~~

El script recibe `enemyId`; actualmente devolverá 404 hasta que se cargue una tabla válida para un enemigo existente.

## Combat

El procesamiento y las consultas privadas de historial requieren una sesión iniciada. El procesamiento exige `PLAYER_ID`, `ENEMY_ID` e `IDEMPOTENCY_KEY` (UUID). Puedes crear una clave desde PowerShell con `$env:IDEMPOTENCY_KEY = [guid]::NewGuid().ToString()`. Las consultas de recientes, fatalidades y replay son públicas.

~~~powershell
$env:PLAYER_ID = '1'
$env:ENEMY_ID = '1'
$env:IDEMPOTENCY_KEY = [guid]::NewGuid().ToString()
.\requests\combat\process.bat
.\requests\combat\get-history-by-player.bat 1 1 50
.\requests\combat\get-win-count.bat 1
.\requests\combat\get-recent.bat 1 50
.\requests\combat\get-replay.bat 1
.\requests\combat\get-recent-fatalities.bat 1 50
~~~

`get-history-by-player.bat` recibe `playerId`, `page` opcional y `limit` opcional. `get-recent.bat` y `get-recent-fatalities.bat` reciben `page` y `limit` opcionales. El módulo permite `limit` de 1 a 100 y usa 50 por defecto. World todavía no tiene enemigos y Loot no tiene tablas cargadas: las referencias inexistentes producen 404; si un combate ganador alcanza la tirada de Loot sin tabla, la transacción completa se revierte.

## Módulos

- `auth/`: registro y login.
- `class/`: listado, detalle, estadísticas escaladas y modificadores.
- `player/`: creación, consulta propia/por ID, ranking, cambio de nombre y asignación de puntos.
- `inventory/`: inventario, catálogo, equipamiento y bonos.
- `world/`: consulta pública y read-only de mapas, enemigos, NPCs y productos NPC.
- `tower/`: pisos, asociaciones de enemigos y progreso máximo.
- `loot/`: tabla de drops por enemigo; configuración inicial pendiente de datos canónicos.
- `combat/`: procesamiento, historial, conteo de victorias y replay fatal.
