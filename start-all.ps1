# PowerShell Unified Launcher for All Applications
Write-Host "=======================================================================" -ForegroundColor Cyan
Write-Host "  Launching All 4 Applications for GitOps CI/CD Platform" -ForegroundColor Cyan
Write-Host "=======================================================================" -ForegroundColor Cyan

$root = $PSScriptRoot

Write-Host "[1/4] Starting CloudCart Backend on port 8081..." -ForegroundColor Yellow
Start-Process cmd -ArgumentList "/k", "cd /d `"$root\cloudcart\backend`" && java -jar target\cloudcart-backend-1.0.0.jar"

Write-Host "[2/4] Starting CloudCart Frontend on port 3001..." -ForegroundColor Yellow
Start-Process cmd -ArgumentList "/k", "cd /d `"$root\cloudcart\frontend`" && npm run dev"

Write-Host "[3/4] Starting Release Control Center Backend on port 8082..." -ForegroundColor Yellow
Start-Process cmd -ArgumentList "/k", "cd /d `"$root\release-control-center\backend`" && java -jar target\release-control-center-backend-1.0.0.jar"

Write-Host "[4/4] Starting Release Control Center Frontend on port 3000..." -ForegroundColor Yellow
Start-Process cmd -ArgumentList "/k", "cd /d `"$root\release-control-center\frontend`" && npm run dev"

Write-Host ""
Write-Host "=======================================================================" -ForegroundColor Green
Write-Host "  All 4 applications launched in separate terminal windows!" -ForegroundColor Green
Write-Host "  (Leave those windows running while using the applications)" -ForegroundColor Green
Write-Host ""
Write-Host "  WEB USER INTERFACES (Open in your browser):" -ForegroundColor White
Write-Host "  - Release Control Center Dashboard: http://localhost:3000" -ForegroundColor Cyan
Write-Host "  - CloudCart Storefront & Lab:       http://localhost:3001" -ForegroundColor Cyan
Write-Host ""
Write-Host "  BACKEND REST APIS:" -ForegroundColor White
Write-Host "  - Release Control Center API:       http://localhost:8082/actuator/health" -ForegroundColor Gray
Write-Host "  - CloudCart Backend API:             http://localhost:8081/actuator/health" -ForegroundColor Gray
Write-Host "=======================================================================" -ForegroundColor Green