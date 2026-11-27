param([ValidateSet("food","alert","advice","gateway")][string]$Service = "food")

Get-Content "$PSScriptRoot\.env" | ForEach-Object {
  if ($_ -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$') {
    Set-Item -Path ("Env:" + $matches[1]) -Value $matches[2]
  }
}

if ($Service -eq "gateway") {
  $env:SERVER_PORT = $env:GATEWAY_HOST_PORT
  Write-Host "Variables chargees pour 'gateway' -> port $($env:SERVER_PORT), Food Service : $($env:FOOD_SERVICE_URI)"
  return
}

switch ($Service) {
  "food"   { $port = $env:FOOD_DB_HOST_PORT;   $db = $env:FOOD_DB_NAME }
  "alert"  { $port = $env:ALERT_DB_HOST_PORT;  $db = $env:ALERT_DB_NAME }
  "advice" { $port = $env:ADVICE_DB_HOST_PORT; $db = $env:ADVICE_DB_NAME }
}

$env:SPRING_DATASOURCE_USERNAME = $env:POSTGRES_USER
$env:SPRING_DATASOURCE_PASSWORD = $env:POSTGRES_PASSWORD
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:$port/$db"
Write-Host "Variables chargees pour '$Service' -> $($env:SPRING_DATASOURCE_URL)"
