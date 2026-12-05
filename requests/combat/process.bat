@echo off
setlocal
if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if not defined PLAYER_ID (
    echo Define PLAYER_ID antes de ejecutar este script.
    exit /b 2
)
if not defined ENEMY_ID (
    echo Define ENEMY_ID antes de ejecutar este script.
    exit /b 2
)
if not defined IDEMPOTENCY_KEY (
    echo Define IDEMPOTENCY_KEY con un UUID antes de ejecutar este script.
    exit /b 2
)

set "REQUEST_BODY=%TEMP%\web-mmorpg-combat-process-%RANDOM%.json"
powershell.exe -NoProfile -Command "$ErrorActionPreference = 'Stop'; $body = @{ playerId = [long]$env:PLAYER_ID; enemyId = [long]$env:ENEMY_ID } | ConvertTo-Json -Compress; [System.IO.File]::WriteAllText($env:REQUEST_BODY, $body, [System.Text.UTF8Encoding]::new($false))"
if errorlevel 1 exit /b %ERRORLEVEL%

curl.exe --include --silent --show-error --fail-with-body --cookie "%AUTH_COOKIE_JAR%" --request POST --header "Content-Type: application/json" --header "Idempotency-Key: %IDEMPOTENCY_KEY%" --data-binary "@%REQUEST_BODY%" "%API_BASE_URL%/combat/process"
set "CURL_EXIT=%ERRORLEVEL%"
del "%REQUEST_BODY%" >nul 2>nul
exit /b %CURL_EXIT%
