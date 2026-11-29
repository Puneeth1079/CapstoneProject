@echo off
title GitOps CI/CD Platform - Stop All Services
echo Stopping all applications on ports 3000, 3001, 8081, 8082...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ports = @(3000, 3001, 8081, 8082); foreach ($p in $ports) { $pids = (Get-NetTCPConnection -LocalPort $p -ErrorAction SilentlyContinue).OwningProcess | Sort-Object -Unique; foreach ($procId in $pids) { if ($procId -and $procId -ne 0) { Write-Host 'Stopping PID' $procId 'on port' $p; Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue } } }"
echo All services stopped successfully.
pause
