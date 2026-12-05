@echo off
setlocal
if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if "%~1"=="" (
    echo Uso: update-progress.bat ^<playerId^> ^<floor^>
    exit /b 2
)
if "%~2"=="" (
    echo Uso: update-progress.bat ^<playerId^> ^<floor^>
    exit /b 2
)

set "TOWER_FLOOR=%~2"
set "REQUEST_BODY=%TEMP%\web-mmorpg-tower-progress-%RANDOM%.json"
powershell.exe -NoProfile -Command "$ErrorActionPreference = 'Stop'; $body = @{ floor = [int]$env:TOWER_FLOOR } | ConvertTo-Json -Compress; [System.IO.File]::WriteAllText($env:REQUEST_BODY, $body, [System.Text.UTF8Encoding]::new($false))"
if errorlevel 1 exit /b %ERRORLEVEL%

curl.exe --include --silent --show-error --fail-with-body --request PUT "%API_BASE_URL%/players/%~1/tower-progress" --header "Content-Type: application/json" --cookie "%AUTH_COOKIE_JAR%" --data-binary "@%REQUEST_BODY%"
set "CURL_EXIT=%ERRORLEVEL%"
del "%REQUEST_BODY%" >nul 2>nul
exit /b %CURL_EXIT%
