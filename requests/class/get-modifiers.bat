@echo off
setlocal

if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if "%~1"=="" (
    echo Uso: get-modifiers.bat ^<classId^>
    exit /b 2
)

curl.exe --include --silent --show-error --fail-with-body --cookie "%AUTH_COOKIE_JAR%" "%API_BASE_URL%/player-class-modifiers/%~1"
exit /b %ERRORLEVEL%
