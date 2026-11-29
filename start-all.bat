@echo off
title GitOps CI/CD Platform - Unified Launcher
color 0A
echo =======================================================================
echo   Metric-Driven GitOps CI/CD Platform Launcher
echo =======================================================================
echo.
set "ROOT=%~dp0"
cd /d "%ROOT%"

echo [1/4] Starting CloudCart Backend (Port 8081)...
start "CloudCart Backend [Port 8081]" cmd /k "cd /d "%ROOT%cloudcart\backend" && java -jar target\cloudcart-backend-1.0.0.jar"

echo [2/4] Starting CloudCart Frontend (Port 3001)...
start "CloudCart Frontend [Port 3001]" cmd /k "cd /d "%ROOT%cloudcart\frontend" && npm run dev"

echo [3/4] Starting Release Control Center Backend (Port 8082)...
start "Control Center Backend [Port 8082]" cmd /k "cd /d "%ROOT%release-control-center\backend" && java -jar target\release-control-center-backend-1.0.0.jar"

echo [4/4] Starting Release Control Center Frontend (Port 3000)...
start "Control Center Frontend [Port 3000]" cmd /k "cd /d "%ROOT%release-control-center\frontend" && npm run dev"

echo.
echo =======================================================================
echo   All 4 applications are launching in separate terminal windows!
echo   (Leave the 4 windows running while you use the platform)
echo.
echo   WEB BROWSER URLS TO OPEN:
echo   -------------------------------------------------------------
echo   1. Release Control Center UI:  http://localhost:3000
echo   2. CloudCart Storefront UI:    http://localhost:3001
echo.
echo   BACKEND APIS:
echo   - CloudCart Backend Health:    http://localhost:8081/actuator/health
echo   - Control Center Health:       http://localhost:8082/actuator/health
echo =======================================================================
echo.
pause
