@echo off
setlocal

if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
set "PLAYER_PAGE=%~1"
set "PLAYER_LIMIT=%~2"
set "PLAYER_ALIVE=%~3"
if not defined PLAYER_PAGE set "PLAYER_PAGE=1"
if not defined PLAYER_LIMIT set "PLAYER_LIMIT=50"
if not defined PLAYER_ALIVE set "PLAYER_ALIVE=true"

curl.exe --include --silent --show-error --fail-with-body --get --cookie "%AUTH_COOKIE_JAR%" --data-urlencode "page=%PLAYER_PAGE%" --data-urlencode "limit=%PLAYER_LIMIT%" --data-urlencode "alive=%PLAYER_ALIVE%" "%API_BASE_URL%/players/ranking"
exit /b %ERRORLEVEL%
