# Demonstration SOAP (Advice Service) - port 8083
$url = "http://localhost:8083/ws"
$hdr = "Content-Type: text/xml; charset=utf-8"

Write-Host "1. WSDL (contract-first)" -ForegroundColor Cyan
curl.exe -s http://localhost:8083/ws/advice.wsdl | Select-Object -First 15

Write-Host "2. GetAdviceByFoodType (DAIRY)" -ForegroundColor Cyan
curl.exe -s -X POST $url -H $hdr --data-binary "@$PSScriptRoot\soap-advice-dairy.xml"

Write-Host "`n3. GetAllAdvice" -ForegroundColor Cyan
curl.exe -s -X POST $url -H $hdr --data-binary "@$PSScriptRoot\soap-advice-all.xml"

Write-Host "`n4. SOAP Fault (categorie inconnue)" -ForegroundColor Cyan
curl.exe -i -s -X POST $url -H $hdr --data-binary "@$PSScriptRoot\soap-advice-invalid.xml"
