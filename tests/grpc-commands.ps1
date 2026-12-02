# Demonstration gRPC (Alert Service) - port 9090

$grpcurlExe = "C:\tools\grpcurl\grpcurl_1.9.4_windows_x86_64\grpcurl.exe"
$server = "localhost:9090"
$svc = "com.freshsave.alert.grpc.v1.AlertGrpcService"

$tmp = Join-Path $env:TEMP "freshsave-grpc.json"
$soon = (Get-Date).AddDays(2).ToString("yyyy-MM-dd")

# Verification grpcurl
if (!(Test-Path $grpcurlExe)) {
    Write-Host "ERREUR : grpcurl.exe introuvable" -ForegroundColor Red
    exit 1
}

# Fonction d'appel gRPC avec fichier JSON
function Invoke-Grpc {
    param(
        [string]$Method,
        [string]$Json
    )

    Set-Content -Path $tmp -Value $Json -Encoding ascii

    $command = '"' + $grpcurlExe + '" -plaintext -d @ ' +
               $server + ' ' + $svc + '/' + $Method +
               ' < "' + $tmp + '"'

    & cmd.exe /d /c $command
}

Write-Host "`n1. Services exposes (reflexion)" -ForegroundColor Cyan
& $grpcurlExe -plaintext $server list

Write-Host "`n2. Description du service (3 RPC)" -ForegroundColor Cyan
& $grpcurlExe -plaintext $server describe $svc

Write-Host "`n3. CreateExpiryAlert (unary)" -ForegroundColor Cyan
$json = '{"food_id":9001,"food_name":"DemoGrpc","expiration_date":"' + $soon + '","threshold_days":3}'
Invoke-Grpc "CreateExpiryAlert" $json

Write-Host "`n4. Meme appel : doublon empeche" -ForegroundColor Cyan
Invoke-Grpc "CreateExpiryAlert" $json

Write-Host "`n5. GetExpiryAlerts (unary)" -ForegroundColor Cyan
Invoke-Grpc "GetExpiryAlerts" '{"only_pending":true}'

Write-Host "`n6. StreamExpiryAlerts (server streaming)" -ForegroundColor Cyan
Invoke-Grpc "StreamExpiryAlerts" '{"max_days_remaining":3}'

Write-Host "`n7. Erreur INVALID_ARGUMENT (food_id = 0)" -ForegroundColor Cyan
$json = '{"food_id":0,"food_name":"X","expiration_date":"' + $soon + '"}'
Invoke-Grpc "CreateExpiryAlert" $json

Remove-Item $tmp -ErrorAction SilentlyContinue

Write-Host "`nDemonstration gRPC terminee." -ForegroundColor Green

