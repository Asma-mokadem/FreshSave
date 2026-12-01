param([string]$Gateway = "http://localhost:8088")

$script:failures = 0
$tmp = Join-Path $env:TEMP "freshsave-regression.json"

function Check([string]$name, [bool]$ok) {
    if ($ok) {
        Write-Host "[OK]   $name" -ForegroundColor Green
    } else {
        Write-Host "[FAIL] $name" -ForegroundColor Red
        $script:failures++
    }
}

function Status([string]$method, [string]$url, [string]$body) {
    $curlArgs = @("-s", "-o", "NUL", "-w", "%{http_code}", "-X", $method, $url)
    if ($body) {
        Set-Content -Path $tmp -Value $body -Encoding ascii
        $curlArgs += @("-H", "Content-Type: application/json", "--data-binary", "@$tmp")
    }
    return (& curl.exe @curlArgs)
}

function Body([string]$method, [string]$url, [string]$body) {
    $curlArgs = @("-s", "-X", $method, $url)
    if ($body) {
        Set-Content -Path $tmp -Value $body -Encoding ascii
        $curlArgs += @("-H", "Content-Type: application/json", "--data-binary", "@$tmp")
    }
    return ((& curl.exe @curlArgs) -join "")
}

$stamp = Get-Date -Format "HHmmss"
$soonName = "RegSoon$stamp"
$farName = "RegFar$stamp"
$soon = (Get-Date).AddDays(2).ToString("yyyy-MM-dd")
$far = (Get-Date).AddDays(20).ToString("yyyy-MM-dd")

Write-Host "Non-regression FreshSave via $Gateway" -ForegroundColor Cyan

Check "Gateway : sante UP" ((Status "GET" "$Gateway/actuator/health" "") -eq "200")

$soonJson = '{"name":"' + $soonName + '","category":"DAIRY","quantity":2,"expirationDate":"' + $soon + '"}'
$soonBody = Body "POST" "$Gateway/api/v1/foods" $soonJson
Check "POST aliment expirant bientot : alerte CREATED" ($soonBody -match '"alertStatus":"CREATED"')
Check "POST : conseil SOAP present" ($soonBody -match '"advice":\[\{')

$farJson = '{"name":"' + $farName + '","category":"MEAT_FISH","quantity":1,"expirationDate":"' + $far + '"}'
$farBody = Body "POST" "$Gateway/api/v1/foods" $farJson
Check "POST aliment lointain : NOT_REQUIRED" ($farBody -match '"alertStatus":"NOT_REQUIRED"')

$list = Body "GET" "$Gateway/api/v1/foods" ""
Check "GET liste : contient les 2 aliments" (($list -match $soonName) -and ($list -match $farName))

$alerts = Body "GET" "$Gateway/api/v1/foods/alerts" ""
Check "GET alertes (gRPC) : alerte de l'aliment" ($alerts -match $soonName)

$dairy = Body "GET" "$Gateway/api/v1/foods/advice?category=DAIRY" ""
Check "GET conseils DAIRY (SOAP)" ($dairy -match "Produits laitiers")

$all = Body "GET" "$Gateway/api/v1/foods/advice" ""
Check "GET tous les conseils : 6 fiches" (([regex]::Matches($all, '"foodCategory"')).Count -eq 6)

Check "GET categorie inconnue : 400" ((Status "GET" "$Gateway/api/v1/foods/advice?category=PIZZA" "") -eq "400")
Check "POST invalide : 400" ((Status "POST" "$Gateway/api/v1/foods" '{"name":"A","category":"DAIRY","quantity":0,"expirationDate":"2030-01-01"}') -eq "400")
Check "GET id inexistant : 404" ((Status "GET" "$Gateway/api/v1/foods/99999999" "") -eq "404")
Check "Route inconnue : 404" ((Status "GET" "$Gateway/autre" "") -eq "404")

$grpc = Get-Command grpcurl -ErrorAction SilentlyContinue
if ($grpc) {
    $services = (& grpcurl -plaintext localhost:9090 list) -join " "
    Check "gRPC : AlertGrpcService expose" ($services -match "AlertGrpcService")
} else {
    Write-Host "[SKIP] grpcurl introuvable" -ForegroundColor Yellow
}

Check "SOAP : WSDL expose" ((Body "GET" "http://localhost:8083/ws/advice.wsdl" "") -match "wsdl:definitions")

# Nettoyage : suppression des aliments crees par ce script
foreach ($created in @($soonBody, $farBody)) {
    $match = [regex]::Match($created, '"food":\{"id":(\d+)')
    if ($match.Success) {
        $id = $match.Groups[1].Value
        Check "DELETE aliment $id : 204" ((Status "DELETE" "$Gateway/api/v1/foods/$id" "") -eq "204")
    }
}

Remove-Item $tmp -ErrorAction SilentlyContinue
Write-Host ""
if ($script:failures -eq 0) {
    Write-Host "NON-REGRESSION : TOUT EST OK" -ForegroundColor Green
    exit 0
}
Write-Host "NON-REGRESSION : $($script:failures) echec(s)" -ForegroundColor Red
exit 1
