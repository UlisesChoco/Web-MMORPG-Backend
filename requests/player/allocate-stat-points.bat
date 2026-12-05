@echo off
setlocal

if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if "%~1"=="" (
    echo Uso: allocate-stat-points.bat ^<playerId^>
    exit /b 2
)
if not defined PLAYER_HP_BONUS set "PLAYER_HP_BONUS=0"
if not defined PLAYER_ATK_BONUS set "PLAYER_ATK_BONUS=0"
if not defined PLAYER_DEF_BONUS set "PLAYER_DEF_BONUS=0"
if not defined PLAYER_STAMINA_BONUS set "PLAYER_STAMINA_BONUS=0"
if not defined PLAYER_ACCURACY_BONUS set "PLAYER_ACCURACY_BONUS=0"
if not defined PLAYER_EVASION_BONUS set "PLAYER_EVASION_BONUS=0"

set "REQUEST_BODY=%TEMP%\web-mmorpg-player-allocation-%RANDOM%.json"
powershell.exe -NoProfile -Command "$ErrorActionPreference = 'Stop'; $body = @{ hpBonus = [int]$env:PLAYER_HP_BONUS; atkBonus = [int]$env:PLAYER_ATK_BONUS; defBonus = [int]$env:PLAYER_DEF_BONUS; staminaBonus = [int]$env:PLAYER_STAMINA_BONUS; accuracyBonus = [int]$env:PLAYER_ACCURACY_BONUS; evasionBonus = [int]$env:PLAYER_EVASION_BONUS } | ConvertTo-Json -Compress; [System.IO.File]::WriteAllText($env:REQUEST_BODY, $body, [System.Text.UTF8Encoding]::new($false))"
if errorlevel 1 exit /b %ERRORLEVEL%

curl.exe --include --silent --show-error --fail-with-body --request POST "%API_BASE_URL%/players/%~1/stat-allocations" --header "Content-Type: application/json" --cookie "%AUTH_COOKIE_JAR%" --data-binary "@%REQUEST_BODY%"
set "CURL_EXIT=%ERRORLEVEL%"
del "%REQUEST_BODY%" >nul 2>nul
exit /b %CURL_EXIT%
