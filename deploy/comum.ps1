$ErrorActionPreference = 'Stop'

function Get-CanonicalPath([string]$Path) {
    $item = Get-Item -LiteralPath $Path
    $parts = @()
    while ($item.Parent) {
        $parts = , $item.Parent.GetFileSystemInfos($item.Name)[0].Name + $parts
        $item = $item.Parent
    }
    Join-Path $item.Name.ToUpper() ($parts -join '\')
}

$Deploy = Get-CanonicalPath $PSScriptRoot
$Repo = Split-Path $Deploy
$EnvFile = Join-Path $Deploy 'prod.env'
Set-Location $Deploy

function Read-ProdEnv {
    if (-not (Test-Path $EnvFile)) {
        throw "Não achei deploy\prod.env. Copie prod.envTemplate para prod.env e rode gerar-senha.ps1."
    }
    $values = @{}
    foreach ($line in Get-Content $EnvFile) {
        if ($line -match '^\s*([A-Z_]+)=(.*)$') {
            $values[$Matches[1]] = $Matches[2].Trim()
        }
    }
    $values
}

function Set-ProdEnv([string]$Key, [string]$Value) {
    $lines = @(Get-Content $EnvFile)
    $found = $false
    $lines = $lines | ForEach-Object {
        if ($_ -match "^$Key=") { $found = $true; "$Key=$Value" } else { $_ }
    }
    if (-not $found) { $lines += "$Key=$Value" }
    [IO.File]::WriteAllText($EnvFile, (($lines -join "`n") + "`n"))
}

function Invoke-Compose {
    & docker compose --profile quick --profile domain --profile stripe-test @args
    if ($LASTEXITCODE -ne 0) { throw "docker compose $($args -join ' ') falhou" }
}

function Test-DbRunning {
    $id = & docker compose ps -q --status running db
    [bool]$id
}

function Invoke-Sql([string]$Sql) {
    $out = & docker compose exec -T db psql -U shop -d shop -tAc $Sql
    if ($LASTEXITCODE -ne 0) { throw "Falha ao consultar o banco" }
    "$out".Trim()
}
