@echo off
title Launch CloudCart Storefront
echo =======================================================================
echo  Starting CloudCart Application (Backend + Frontend)
echo =======================================================================

echo [1/2] Starting CloudCart Backend (Spring Boot on Port 8081)...
start "CloudCart Backend (8081)" cmd /k "cd /d "%~dp0cloudcart\backend" && mvn spring-boot:run"

echo [2/2] Starting CloudCart Frontend (React Vite on Port 3001)...
start "CloudCart Frontend (3001)" cmd /k "cd /d "%~dp0cloudcart\frontend" && npm run dev"

echo.
echo =======================================================================
echo  CloudCart is launching:
echo  - Storefront UI:  http://localhost:3001
echo  - Backend API:    http://localhost:8081
echo  - Health Check:   http://localhost:8081/actuator/health
echo =======================================================================
pause
