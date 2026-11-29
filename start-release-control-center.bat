@echo off
title Launch Release Control Center
echo =======================================================================
echo  Starting GitOps Release Control Center (Backend + Frontend)
echo =======================================================================

echo [1/2] Starting Control Center Backend (Spring Boot on Port 8082)...
start "Release Control Center Backend (8082)" cmd /k "cd /d "%~dp0release-control-center\backend" && mvn spring-boot:run"

echo [2/2] Starting Control Center Frontend (React Vite on Port 3000)...
start "Release Control Center Frontend (3000)" cmd /k "cd /d "%~dp0release-control-center\frontend" && npm run dev"

echo.
echo =======================================================================
echo  GitOps Release Control Center is launching:
echo  - Management UI:  http://localhost:3000
echo  - Backend API:    http://localhost:8082
echo  - Health Check:   http://localhost:8082/actuator/health
echo =======================================================================
pause
