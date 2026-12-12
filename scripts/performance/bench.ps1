param(
    [ValidateSet('start', 'run', 'restore')]
    [string]$Mode = 'run'
)

$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
Set-Location $repo

function Restore-DockerSecrets {
    # The existing local container already contains the values used for previous
    # successful runs. Read them in memory, without printing or writing any secrets.
    $container = 'finance-api-api-1'
    $raw = docker inspect --format '{{json .Config.Env}}' $container 2>$null
    if ($LASTEXITCODE -ne 0 -or -not $raw) {
        throw "Existing container $container not found. Restore your FINANCETRACK_ADMIN_EMAIL, FINANCETRACK_ADMIN_PASSWORD, and FINANCETRACK_JWT_SECRET in the current terminal first."
    }
    $values = $raw | ConvertFrom-Json
    foreach ($key in @('FINANCETRACK_ADMIN_EMAIL', 'FINANCETRACK_ADMIN_PASSWORD', 'FINANCETRACK_JWT_SECRET')) {
        if (-not [Environment]::GetEnvironmentVariable($key, 'Process')) {
            $prefix = "$key="
            $match = $values | Where-Object { $_.StartsWith($prefix, [System.StringComparison]::Ordinal) } | Select-Object -First 1
            if (-not $match) { throw "Missing required Docker setting $key. Set it locally without sharing its value." }
            [Environment]::SetEnvironmentVariable($key, $match.Substring($prefix.Length), 'Process')
        }
    }
}

switch ($Mode) {
    'start' {
        Restore-DockerSecrets
        Write-Host 'Starting local benchmark configuration (higher rate limit only for this run)...'
        docker compose -f compose.full.yaml -f compose.benchmark.yaml up --build -d
        if ($LASTEXITCODE -ne 0) { throw 'Docker Compose build/start failed.' }
        Write-Host 'Benchmark API started. Run bench.ps1 -Mode run after /api/v1/health responds with 200.'
    }
    'run' {
        Restore-DockerSecrets
        $configured = docker inspect --format '{{json .Config.Env}}' finance-api-api-1 | ConvertFrom-Json
        if (-not ($configured -contains 'FINANCETRACK_RATE_LIMIT_GENERAL=20000')) {
            throw 'Benchmark rate limit is not active. Run bench.ps1 -Mode start first.'
        }
        try {
            $health = Invoke-WebRequest -Uri 'http://localhost:8080/api/v1/health' -UseBasicParsing
            if ($health.StatusCode -ne 200) { throw 'Health check failed.' }
        } catch { throw 'Local API is not ready; check docker ps or docker logs.' }
        $body = @{ email = $env:FINANCETRACK_ADMIN_EMAIL; password = $env:FINANCETRACK_ADMIN_PASSWORD } | ConvertTo-Json
        try {
            $login = Invoke-RestMethod -Uri 'http://localhost:8080/api/v1/auth/login' -Method Post -ContentType 'application/json' -Body $body
        } catch { throw 'Admin login failed. Check the saved admin credentials or auth rate limit.' }
        if (-not $login.accessToken) { throw 'Login did not provide an access token.' }
        $reports = Join-Path $repo 'reports\performance'
        New-Item -ItemType Directory -Path $reports -Force | Out-Null
        $scriptFolder = (Resolve-Path (Join-Path $repo 'scripts\performance')).Path
        Write-Host 'Running 200 requests/sec for 30 seconds against authenticated GET /api/v1/budgets...'
        docker run --rm `
            -e 'BASE_URL=http://host.docker.internal:8080' `
            -e "API_TOKEN=$($login.accessToken)" `
            -v "${scriptFolder}:/scripts:ro" `
            -v "${reports}:/results" `
            grafana/k6 run --summary-export /results/k6-budgets-summary.json /scripts/budgets.k6.js
        if ($LASTEXITCODE -ne 0) {
            Write-Warning 'k6 had threshold violations or a runtime error. Inspect the output and report; do not claim the target passed.'
        } else { Write-Host 'k6 completed with all configured thresholds met.' }
        Write-Host 'Saved results in reports/performance/k6-budgets-summary.json'
        Write-Host 'IMPORTANT: Restore normal limits with bench.ps1 -Mode restore.'
    }
    'restore' {
        Restore-DockerSecrets
        Write-Host 'Restoring the standard rate limit and normal Docker Compose configuration...'
        docker compose -f compose.full.yaml up -d --force-recreate
        if ($LASTEXITCODE -ne 0) { throw 'Normal Docker Compose restore failed.' }
        Write-Host 'Normal configuration restored (general rate limit defaults to 120/min/IP).'
    }
}
