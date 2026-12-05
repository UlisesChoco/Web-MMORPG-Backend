@echo off
setlocal

if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if "%~1"=="" (
    echo Uso: add-item.bat ^<playerId^>
    exit /b 2
)
if not defined ITEM_ID (
    echo Define ITEM_ID con el ID de un item existente del catalogo.
    exit /b 2
)

set "REQUEST_BODY=%TEMP%\web-mmorpg-inventory-add-%RANDOM%.json"
powershell.exe -NoProfile -Command "$ErrorActionPreference = 'Stop'; $body = @{ itemId = [long]$env:ITEM_ID } | ConvertTo-Json -Compress; [System.IO.File]::WriteAllText($env:REQUEST_BODY, $body, [System.Text.UTF8Encoding]::new($false))"
if errorlevel 1 exit /b %ERRORLEVEL%

curl.exe --include --silent --show-error --fail-with-body --request POST "%API_BASE_URL%/players/%~1/inventory/items" --header "Content-Type: application/json" --cookie "%AUTH_COOKIE_JAR%" --data-binary "@%REQUEST_BODY%"
set "CURL_EXIT=%ERRORLEVEL%"
del "%REQUEST_BODY%" >nul 2>nul
exit /b %CURL_EXIT%