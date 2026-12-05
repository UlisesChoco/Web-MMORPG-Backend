@echo off
setlocal

if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if "%~2"=="" (
    echo Uso: unequip-item.bat ^<playerId^> ^<inventoryItemId^>
    exit /b 2
)

curl.exe --include --silent --show-error --fail-with-body --request DELETE --cookie "%AUTH_COOKIE_JAR%" "%API_BASE_URL%/players/%~1/inventory/items/%~2/equipment"
exit /b %ERRORLEVEL%