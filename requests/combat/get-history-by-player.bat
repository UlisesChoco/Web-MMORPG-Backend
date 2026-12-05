@echo off
setlocal
if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if "%~1"=="" (
    echo Uso: get-history-by-player.bat ^<playerId^> [page] [limit]
    exit /b 2
)
set "PAGE=%~2"
set "LIMIT=%~3"
if not defined PAGE set "PAGE=1"
if not defined LIMIT set "LIMIT=50"
curl.exe --include --silent --show-error --fail-with-body --get --cookie "%AUTH_COOKIE_JAR%" --data-urlencode "page=%PAGE%" --data-urlencode "limit=%LIMIT%" "%API_BASE_URL%/combat-history/by-player/%~1"
exit /b %ERRORLEVEL%
