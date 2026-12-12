. "$PSScriptRoot\comum.ps1"

if (-not (Test-DbRunning)) {
    Write-Host 'A loja já está desligada.'
    exit 0
}

$toDeliver = [int](Invoke-Sql "select count(*) from orders where status = 'PAID'")
$pending = [int](Invoke-Sql "select count(*) from orders where status = 'PENDING'")
if ($toDeliver -gt 0 -or $pending -gt 0) {
    Write-Host "Ainda há $toDeliver pago(s) para entregar e $pending Pix em andamento."
    Write-Host 'Desligando agora, um Pix pago nesse meio tempo só é confirmado quando a loja voltar.'
    $answer = Read-Host 'Desligar mesmo assim? (s/N)'
    if ($answer -ne 's') { exit 0 }
}

Invoke-Sql 'update store_settings set open = false where id = 1' | Out-Null
& "$PSScriptRoot\backup.ps1"
Invoke-Compose down
Write-Host 'Loja fechada e desligada. Os dados continuam no volume shop_shop-prod-db.'
