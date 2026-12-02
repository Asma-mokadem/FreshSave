param([string]$Gateway = "http://localhost:8088")

Set-Location (Split-Path -Parent $PSScriptRoot)
Write-Host "Remise a zero des donnees FreshSave..." -ForegroundColor Cyan
docker compose down -v
docker compose up --build -d

Write-Host "Attente des conteneurs (max 4 min)..." -ForegroundColor Cyan
$deadline = (Get-Date).AddMinutes(4)
do {
    Start-Sleep -Seconds 10
    $health = docker compose ps --format "{{.Name}} {{.Health}}"
    $notReady = @($health | Where-Object { $_ -notmatch "healthy" })
    Write-Host ("  pas encore sains : " + $notReady.Count)
} while ($notReady.Count -gt 0 -and (Get-Date) -lt $deadline)

if ($notReady.Count -gt 0) {
    Write-Host "ECHEC : tous les conteneurs ne sont pas sains" -ForegroundColor Red
    docker compose ps
    exit 1
}

$tmp = Join-Path $env:TEMP "freshsave-demo.json"
function Add-Food($name, $category, $qty, $days) {
    $date = (Get-Date).AddDays($days).ToString("yyyy-MM-dd")
    ('{"name":"' + $name + '","category":"' + $category + '","quantity":' + $qty + ',"expirationDate":"' + $date + '"}') |
        Set-Content $tmp -Encoding ascii
    curl.exe -s -X POST "$Gateway/api/v1/foods" -H "Content-Type: application/json" --data-binary "@$tmp" | Out-Null
}

Add-Food "Yaourt" "DAIRY" 4 -2
Add-Food "Lait" "DAIRY" 2 1
Add-Food "Poulet" "MEAT_FISH" 1 15
Remove-Item $tmp -ErrorAction SilentlyContinue

Write-Host "Etat final :" -ForegroundColor Green
docker compose ps
curl.exe -s "$Gateway/api/v1/foods"
Write-Host ""
Write-Host "PRET POUR LA DEMONSTRATION" -ForegroundColor Green
