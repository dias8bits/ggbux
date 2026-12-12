. "$PSScriptRoot\comum.ps1"

if (-not (Test-Path $EnvFile)) {
    Copy-Item (Join-Path $Deploy 'prod.envTemplate') $EnvFile
}
$envs = Read-ProdEnv

function New-Secret([int]$Bytes) {
    $buffer = New-Object byte[] $Bytes
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($buffer)
    ($buffer | ForEach-Object { $_.ToString('x2') }) -join ''
}

if (-not $envs['DB_PASSWORD']) {
    Set-ProdEnv 'DB_PASSWORD' (New-Secret 24)
    Write-Host 'DB_PASSWORD gerado.'
}
if (-not $envs['JWT_SECRET']) {
    Set-ProdEnv 'JWT_SECRET' (New-Secret 48)
    Write-Host 'JWT_SECRET gerado.'
}

$volume = & docker volume ls -q --filter name=^shop_shop-prod-db$
$initialized = $false
if ($volume) {
    & docker run --rm -v shop_shop-prod-db:/data postgres:16-alpine test -f /data/PG_VERSION
    $initialized = $LASTEXITCODE -eq 0
}
if ($initialized) {
    Write-Host ''
    Write-Host 'O banco de produção já existe e o admin dele já foi criado.'
    Write-Host 'Para trocar só a senha, use o painel (Senha do admin).'
    $answer = Read-Host 'Substituir o admin do banco pelo usuário e senha que você vai digitar agora? Encerra todas as sessões. (s/N)'
    if ($answer -ne 's') { exit 0 }
}

$username = Read-Host "Usuário do admin [$(if ($envs['ADMIN_USERNAME']) { $envs['ADMIN_USERNAME'] } else { 'admin' })]"
if (-not $username) { $username = if ($envs['ADMIN_USERNAME']) { $envs['ADMIN_USERNAME'] } else { 'admin' } }
if ($username -notmatch '^[A-Za-z0-9_.-]{3,100}$') { throw 'Use de 3 a 100 letras, números, ponto, hífen ou sublinhado no usuário.' }

while ($true) {
    $first = Read-Host 'Senha do admin (12 a 64 caracteres)' -AsSecureString
    $second = Read-Host 'Repita a senha' -AsSecureString
    $a = [Runtime.InteropServices.Marshal]::PtrToStringBSTR([Runtime.InteropServices.Marshal]::SecureStringToBSTR($first))
    $b = [Runtime.InteropServices.Marshal]::PtrToStringBSTR([Runtime.InteropServices.Marshal]::SecureStringToBSTR($second))
    if ($a -ne $b) { Write-Host 'As senhas não conferem.'; continue }
    if ($a.Length -lt 12 -or $a.Length -gt 64) { Write-Host 'A senha precisa ter entre 12 e 64 caracteres.'; continue }
    break
}

$OutputEncoding = New-Object Text.UTF8Encoding $false
$hash = ($a | & docker run --rm -i caddy:2-alpine caddy hash-password | Select-Object -Last 1).Trim()
$a = $null; $b = $null
if ($LASTEXITCODE -ne 0 -or $hash -notmatch '^\$2[aby]\$') { throw 'Não consegui gerar o hash (o Docker está ligado?)' }

Set-ProdEnv 'ADMIN_USERNAME' $username
Set-ProdEnv 'ADMIN_PASSWORD_HASH' $hash

if ($initialized) {
    if (-not (Test-DbRunning)) { Invoke-Compose up -d --wait db }
    $sql = "update admin_account set username = '" + $username + "', password_hash = '" + $hash + "', token_version = token_version + 1, password_changed_at = now() where id = 1"
    Invoke-Sql $sql | Out-Null
    Write-Host ''
    Write-Host 'Admin substituído e sessões encerradas. Entre no painel com o usuário e a senha novos.'
    exit 0
}

Write-Host ''
Write-Host 'Usuário e hash da senha salvos em deploy\prod.env.'
Write-Host 'Falta colar a chave sk_test_ (ou sk_live_) da Stripe em STRIPE_SECRET_KEY.'
