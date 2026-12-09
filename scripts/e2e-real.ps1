# 真实后端 E2E：启动 MySQL profile 后端 → Playwright 登录并读取订单 → 停止后端
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$frontend = Join-Path $root 'frontend/user'
$backend = Join-Path $root 'backend'
$backendLog = Join-Path $env:TEMP 'fooddelivery-e2e-backend.log'

$backendStarted = $false
if (-not (Get-NetTCPConnection -LocalPort 8082 -State Listen -ErrorAction SilentlyContinue)) {
    $env:DB_URL = [Environment]::GetEnvironmentVariable('DB_URL', 'User')
    $env:DB_USERNAME = [Environment]::GetEnvironmentVariable('DB_USERNAME', 'User')
    $env:DB_PASSWORD = [Environment]::GetEnvironmentVariable('DB_PASSWORD', 'User')
    $env:SECURITY_JWT_SECRET = [Environment]::GetEnvironmentVariable('SECURITY_JWT_SECRET', 'User')
    $env:SERVER_PORT = '8082'
    # mysql profile 默认关闭鉴权，E2E 要验证真实 JWT，因此显式打开
    $env:SECURITY_ENABLED = 'true'
    $env:SPRING_PROFILES_ACTIVE = 'mysql'

    Start-Process -FilePath 'powershell' -ArgumentList @(
        '-NoProfile',
        '-ExecutionPolicy', 'Bypass',
        '-Command',
        "Set-Location '$backend'; .\mvnw.cmd -B -q spring-boot:run *> '$backendLog'"
    ) -WindowStyle Hidden
    $backendStarted = $true

    $ready = $false
    for ($i = 0; $i -lt 60; $i++) {
        Start-Sleep -Seconds 2
        try {
            $health = Invoke-RestMethod -Uri 'http://127.0.0.1:8082/actuator/health' -TimeoutSec 2
            if ($health.status -eq 'UP') {
                $ready = $true
                break
            }
        } catch {
            # 还没启动完成
        }
    }
    if (-not $ready) {
        throw "后端未在 120 秒内启动，日志：$backendLog"
    }
}

try {
    Set-Location $frontend
    node node_modules/@playwright/test/cli.js test -c playwright.real.config.ts
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
} finally {
    if ($backendStarted) {
        $conn = Get-NetTCPConnection -LocalPort 8082 -State Listen -ErrorAction SilentlyContinue
        if ($conn) {
            $conn.OwningProcess | Select-Object -Unique | ForEach-Object {
                Stop-Process -Id $_ -Force -ErrorAction SilentlyContinue
            }
        }
    }
}
