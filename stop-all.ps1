# Stop all 4 services by port
Write-Host "Stopping all applications on ports 3000, 3001, 8081, 8082..." -ForegroundColor Yellow
$ports = @(3000, 3001, 8081, 8082)
foreach ($p in $ports) {
    $pids = (Get-NetTCPConnection -LocalPort $p -ErrorAction SilentlyContinue).OwningProcess | Sort-Object -Unique
    foreach ($procId in $pids) {
        if ($procId -and $procId -ne 0) {
            Write-Host "Stopping process PID $procId on port $p..." -ForegroundColor Red
            Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue
        }
    }
}
Write-Host "All applications stopped successfully." -ForegroundColor Green
