. "$PSScriptRoot\comum.ps1"

$keep = 30
$dir = Join-Path $Deploy 'backups'
New-Item -ItemType Directory -Force $dir | Out-Null

if (-not (Test-DbRunning)) {
    Invoke-Compose up -d --wait db
}

$name = "shop-$(Get-Date -Format 'yyyy-MM-dd_HH-mm-ss').dump"
& docker compose exec -T db pg_dump -U shop -d shop -Fc -f "/tmp/$name"
if ($LASTEXITCODE -ne 0) { throw 'pg_dump falhou' }
& docker compose cp "db:/tmp/$name" (Join-Path $dir $name)
if ($LASTEXITCODE -ne 0) { throw 'Não consegui copiar o backup do container' }
& docker compose exec -T db rm "/tmp/$name"

Get-ChildItem $dir -Filter 'shop-*.dump' | Sort-Object Name -Descending | Select-Object -Skip $keep | Remove-Item

Write-Host "Backup salvo em $(Join-Path $dir $name)"
