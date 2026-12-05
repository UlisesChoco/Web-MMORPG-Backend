@echo off
setlocal
if not defined API_BASE_URL set "API_BASE_URL=http://localhost:8080"
set "PAGE=%~1"
set "LIMIT=%~2"
if not defined PAGE set "PAGE=1"
if not defined LIMIT set "LIMIT=50"
curl.exe --include --silent --show-error --fail-with-body --get --data-urlencode "page=%PAGE%" --data-urlencode "limit=%LIMIT%" "%API_BASE_URL%/fatal-combat-replay/recent-fatalities"
exit /b %ERRORLEVEL%
