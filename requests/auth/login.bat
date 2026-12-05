@echo off
setlocal

if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if not defined AUTH_COOKIE_JAR set "AUTH_COOKIE_JAR=%TEMP%\web-mmorpg-cookies.txt"
if not defined AUTH_EMAIL (
    echo Define AUTH_EMAIL antes de ejecutar este script.
    exit /b 2
)
if not defined AUTH_PASSWORD (
    echo Define AUTH_PASSWORD antes de ejecutar este script.
    exit /b 2
)

set "REQUEST_BODY=%TEMP%\web-mmorpg-auth-login-%RANDOM%.json"
powershell.exe -NoProfile -Command "$body = @{ email = $env:AUTH_EMAIL; password = $env:AUTH_PASSWORD } | ConvertTo-Json -Compress; [System.IO.File]::WriteAllText($env:REQUEST_BODY, $body, [System.Text.UTF8Encoding]::new($false))"
if errorlevel 1 exit /b %ERRORLEVEL%

curl.exe --include --silent --show-error --fail-with-body --request POST "%API_BASE_URL%/auth/login" --header "Content-Type: application/json" --data-binary "@%REQUEST_BODY%" --cookie-jar "%AUTH_COOKIE_JAR%"
set "CURL_EXIT=%ERRORLEVEL%"
del "%REQUEST_BODY%" >nul 2>nul
exit /b %CURL_EXIT%
