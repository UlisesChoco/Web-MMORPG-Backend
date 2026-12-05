@echo off
setlocal
if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
curl.exe --include --silent --show-error --fail-with-body "%API_BASE_URL%/map"
exit /b %ERRORLEVEL%
