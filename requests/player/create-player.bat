@echo off
setlocal

if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if not defined PLAYER_CLASS_ID (
    echo Define PLAYER_CLASS_ID con el ID de una clase existente.
    exit /b 2
)
if not defined PLAYER_NAME (
    echo Define PLAYER_NAME antes de ejecutar este script.
    exit /b 2
)

set "REQUEST_BODY=%TEMP%\web-mmorpg-player-create-%RANDOM%.json"
powershell.exe -NoProfile -Command "$ErrorActionPreference = 'Stop'; $body = @{ classId = [long]$env:PLAYER_CLASS_ID; name = $env:PLAYER_NAME } | ConvertTo-Json -Compress; [System.IO.File]::WriteAllText($env:REQUEST_BODY, $body, [System.Text.UTF8Encoding]::new($false))"
if errorlevel 1 exit /b %ERRORLEVEL%

curl.exe --include --silent --show-error --fail-with-body --request POST "%API_BASE_URL%/players" --header "Content-Type: application/json" --cookie "%AUTH_COOKIE_JAR%" --data-binary "@%REQUEST_BODY%"
set "CURL_EXIT=%ERRORLEVEL%"
del "%REQUEST_BODY%" >nul 2>nul
exit /b %CURL_EXIT%
