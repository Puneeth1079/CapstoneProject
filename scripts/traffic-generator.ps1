<#
.SYNOPSIS
  CloudCart Continuous Synthetic Traffic Generator for Prometheus Metrics.
.DESCRIPTION
  Generates continuous realistic user traffic against CloudCart endpoints:
  - Product browsing
  - Inventory checks
  - Customer profile lookups
  - Order checkout and placements
  This feeds Spring Boot Actuator & Micrometer metrics so Prometheus can evaluate
  HTTP success rate, P95 latency, and order transaction success rate during rollouts.
#>

param(
  [string]$BaseUrl = "http://localhost:8081",
  [int]$RequestsPerMinute = 60,
  [int]$DurationSeconds = 300
)

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "  CloudCart Synthetic User Traffic Generator" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "Target: $BaseUrl"
Write-Host "Rate:   $RequestsPerMinute req/min (~1 req/sec)"
Write-Host "Period: $DurationSeconds seconds"
Write-Host "Press Ctrl+C to terminate early."
Write-Host "----------------------------------------------------------"

$startTime = Get-Date
$endTime = $startTime.AddSeconds($DurationSeconds)
$totalSent = 0
$totalSuccess = 0
$totalFail = 0

$customers = @(1, 2, 3)
$products = @(1, 2, 3, 4)

while ((Get-Date) -lt $endTime) {
  $rand = Get-Random -Minimum 1 -Maximum 100
  $totalSent++

  try {
    if ($rand -le 50) {
      # 50% Product catalog browsing
      $prodId = $products[(Get-Random -Minimum 0 -Maximum $products.Count)]
      $resp = Invoke-WebRequest -Uri "$BaseUrl/api/products/$prodId" -Method Get -TimeoutSec 5 -UseBasicParsing
      $totalSuccess++
      Write-Host "[HTTP $($resp.StatusCode)] GET /api/products/$prodId" -ForegroundColor Gray
    }
    elseif ($rand -le 75) {
      # 25% Inventory checks
      $prodId = $products[(Get-Random -Minimum 0 -Maximum $products.Count)]
      $resp = Invoke-WebRequest -Uri "$BaseUrl/api/inventory/$prodId" -Method Get -TimeoutSec 5 -UseBasicParsing
      $totalSuccess++
      Write-Host "[HTTP $($resp.StatusCode)] GET /api/inventory/$prodId" -ForegroundColor Gray
    }
    elseif ($rand -le 85) {
      # 10% Customer query
      $custId = $customers[(Get-Random -Minimum 0 -Maximum $customers.Count)]
      $resp = Invoke-WebRequest -Uri "$BaseUrl/api/customers/$custId" -Method Get -TimeoutSec 5 -UseBasicParsing
      $totalSuccess++
      Write-Host "[HTTP $($resp.StatusCode)] GET /api/customers/$custId" -ForegroundColor Gray
    }
    else {
      # 15% Business Order Checkout Placement
      $custId = $customers[(Get-Random -Minimum 0 -Maximum $customers.Count)]
      $prodId = $products[(Get-Random -Minimum 0 -Maximum $products.Count)]
      $body = @{
        customerId = $custId
        items = @(
          @{
            productId = $prodId
            quantity = (Get-Random -Minimum 1 -Maximum 3)
          }
        )
      } | ConvertTo-Json

      $resp = Invoke-WebRequest -Uri "$BaseUrl/api/orders" -Method Post -Body $body -ContentType "application/json" -TimeoutSec 5 -UseBasicParsing
      $totalSuccess++
      Write-Host "[HTTP $($resp.StatusCode)] POST /api/orders (Success)" -ForegroundColor Green
    }
  }
  catch {
    $totalFail++
    $statusCode = $_.Exception.Response.StatusCode.value__
    Write-Host "[HTTP $statusCode] Request Failed: $($_.Exception.Message)" -ForegroundColor Red
  }

  # Rate limit sleep
  $sleepMs = [int](60000 / $RequestsPerMinute)
  Start-Sleep -Milliseconds $sleepMs
}

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host " Traffic Generation Finished" -ForegroundColor Cyan
Write-Host " Total Requests: $totalSent | Successful: $totalSuccess | Failed: $totalFail" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan
