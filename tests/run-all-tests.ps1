$root = Split-Path -Parent $PSScriptRoot
$failed = @()

foreach ($service in @("food-service", "alert-service", "advice-service", "api-gateway")) {
    Write-Host ""
    Write-Host "=== $service ===" -ForegroundColor Cyan
    Push-Location (Join-Path $root $service)
    $output = mvn -B clean test 2>&1
    $code = $LASTEXITCODE
    Pop-Location

    $summary = $output | Select-String "Tests run:" | Select-Object -Last 1
    Write-Host $summary
    if ($code -ne 0) {
        $failed += $service
        Write-Host "ECHEC : $service" -ForegroundColor Red
    } else {
        Write-Host "OK : $service" -ForegroundColor Green
    }
}

Write-Host ""
if ($failed.Count -eq 0) {
    Write-Host "TOUS LES TESTS PASSENT" -ForegroundColor Green
    exit 0
}
Write-Host ("Services en echec : " + ($failed -join ", ")) -ForegroundColor Red
exit 1
