. "$PSScriptRoot\comum.ps1"

$envs = Read-ProdEnv
foreach ($key in 'DB_PASSWORD', 'JWT_SECRET', 'ADMIN_USERNAME', 'ADMIN_PASSWORD_HASH', 'STRIPE_SECRET_KEY', 'STORE_ORIGIN') {
    if (-not $envs[$key]) { throw "Preencha $key em deploy\prod.env (gerar-senha.ps1 cuida do banco, JWT e admin)." }
}
$tunnel = if ($envs['TUNNEL_TOKEN']) { 'domain' } else { 'quick' }
$profiles = @('--profile', $tunnel)

if ($envs['STRIPE_SECRET_KEY'] -like 'sk_test_*') {
    Write-Host 'Chave de teste: pegando o segredo do webhook da Stripe CLI...'
    $output = & docker compose run --rm --no-deps --entrypoint sh stripe-listen -c 'stripe listen --api-key $STRIPE_SECRET_KEY --print-secret'
    $secret = @($output) | Where-Object { $_ -match '^whsec_' } | Select-Object -First 1
    if (-not $secret) { throw 'A Stripe CLI não devolveu o segredo. Confira a STRIPE_SECRET_KEY em deploy\prod.env.' }
    if ($secret.Trim() -ne $envs['STRIPE_WEBHOOK_SECRET']) {
        Set-ProdEnv 'STRIPE_WEBHOOK_SECRET' $secret.Trim()
    }
    $profiles += @('--profile', 'stripe-test')
} elseif (-not $envs['STRIPE_WEBHOOK_SECRET']) {
    throw 'Preencha STRIPE_WEBHOOK_SECRET em deploy\prod.env com o segredo do endpoint cadastrado na Stripe.'
}

& docker compose @profiles up -d --build
if ($LASTEXITCODE -ne 0) { throw 'docker compose up falhou' }

Write-Host 'Esperando a API...'
$ready = $false
for ($i = 0; $i -lt 60 -and -not $ready; $i++) {
    try {
        Invoke-RestMethod 'http://localhost:8081/api/store' -TimeoutSec 3 | Out-Null
        $ready = $true
    } catch {
        Start-Sleep -Seconds 2
    }
}
if (-not $ready) { throw 'A API não respondeu. Veja: docker compose logs api' }

if ($tunnel -eq 'quick') {
    Write-Host 'Esperando a URL do túnel...'
    $url = $null
    for ($i = 0; $i -lt 30 -and -not $url; $i++) {
        $logs = (& docker compose logs --no-color tunnel-quick) -join "`n"
        $found = [regex]::Matches($logs, 'https://(?!api\.)[a-z0-9-]+\.trycloudflare\.com')
        if ($found.Count -gt 0) { $url = $found[$found.Count - 1].Value } else { Start-Sleep -Seconds 2 }
    }
    if (-not $url) { throw 'Não achei a URL do túnel. Veja: docker compose logs tunnel-quick' }

    $config = Join-Path $Repo 'frontend\projects\store\public\config.json'
    $branch = (& git -C $Repo rev-parse --abbrev-ref HEAD).Trim()
    & git -C $Repo fetch -q origin master
    $ahead = [int](& git -C $Repo rev-list --count origin/master..HEAD)
    $publish = $branch -eq 'master' -and $ahead -eq 0
    if ($publish) {
        & git -C $Repo merge -q --ff-only origin/master
        if ($LASTEXITCODE -ne 0) { throw 'Não consegui atualizar o master com o origin/master. Veja: git status' }
    }
    $current = (Get-Content $config -Raw | ConvertFrom-Json).apiUrl
    if ($current -eq $url) {
        Write-Host "A loja já aponta para $url"
    } else {
        [IO.File]::WriteAllText($config, "{`n  `"apiUrl`": `"$url`"`n}`n")
        if (-not $publish) {
            Write-Host "config.json atualizado para $url, mas não publiquei: há commits locais não enviados ou você não está no master."
            Write-Host 'Faça o commit do config.json e o push quando estiver pronto.'
        } else {
            & git -C $Repo commit -q -m 'fix: store api url' -- 'frontend/projects/store/public/config.json'
            & git -C $Repo push -q origin master
            if ($LASTEXITCODE -ne 0) { throw 'git push falhou' }
            Write-Host "Loja apontada para $url. O Cloudflare Pages publica em ~1 minuto."
        }
    }
}

Write-Host ''
Write-Host 'Painel: http://localhost:8081 (abra a loja por lá)'
Start-Process 'http://localhost:8081'
