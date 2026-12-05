@echo off
setlocal

if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if "%~2"=="" (
    echo Uso: list-items.bat ^<requiredLevel^> ^<onlyHigherThan:true^|false^> [slot]
    exit /b 2
)

if "%~3"=="" (
    set "ITEMS_URL=%API_BASE_URL%/items?requiredLevel=%~1^&onlyHigherThan=%~2"
) else (
    set "ITEMS_URL=%API_BASE_URL%/items?requiredLevel=%~1^&onlyHigherThan=%~2^&slot=%~3"
)

curl.exe --include --silent --show-error --fail-with-body --cookie "%AUTH_COOKIE_JAR%" "%ITEMS_URL%"
exit /b %ERRORLEVEL%