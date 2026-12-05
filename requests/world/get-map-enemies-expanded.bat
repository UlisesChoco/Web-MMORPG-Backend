@echo off
setlocal
if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
if "%~1"=="" (echo Uso: get-map-enemies-expanded.bat ^<mapId^>& exit /b 2)
curl.exe --include --silent --show-error --fail-with-body "%API_BASE_URL%/map/enemies-expanded/%~1"
exit /b %ERRORLEVEL%
