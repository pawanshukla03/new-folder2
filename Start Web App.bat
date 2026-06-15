@echo off
REM Double-click this file to start the web app and open your browser when the server is ready.
setlocal

where npm >nul 2>&1
if errorlevel 1 (
  echo.
  echo  Node.js was not found. Install LTS from https://nodejs.org
  echo  Then double-click this file again.
  echo.
  pause
  exit /b 1
)

start "Receipt Scanner Web — Vite" cmd /k "cd /d ""%~dp0web"" && echo Installing / updating dependencies... && npm install && echo. && echo Server: http://localhost:5173  && echo Close this window to stop the server. && echo. && npm run dev"

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0Open-Web-When-Ready.ps1"

endlocal
exit /b 0
