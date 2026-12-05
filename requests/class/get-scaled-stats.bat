@echo off
setlocal EnableDelayedExpansion

if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if "%~1"=="" (
    echo Uso: get-scaled-stats.bat ^<classId^> [query]
    echo Ejemplo: get-scaled-stats.bat 1 "hp=5&level=10"
    exit /b 2
)
set "CLASS_QUERY=%~2"
if not defined CLASS_QUERY set "CLASS_QUERY=level=1"

curl.exe --include --silent --show-error --fail-with-body --cookie "%AUTH_COOKIE_JAR%" "%API_BASE_URL%/player-class/scaled-stats/%~1?!CLASS_QUERY!"
exit /b %ERRORLEVEL%
