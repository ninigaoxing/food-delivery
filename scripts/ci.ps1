# FoodDelivery 本地 CI：后端测试 + 前端单测/类型检查/构建
# 用法：powershell -ExecutionPolicy Bypass -File scripts/ci.ps1
$ErrorActionPreference = 'Stop'
$env:CI = 'true'
$root = Split-Path -Parent $PSScriptRoot

Push-Location (Join-Path $root 'backend')
try {
    .\mvnw.cmd -B test
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
} finally {
    Pop-Location
}

Push-Location (Join-Path $root 'frontend/user')
try {
    pnpm install --frozen-lockfile --ignore-scripts
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    pnpm test
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    pnpm typecheck
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    pnpm build
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
} finally {
    Pop-Location
}

Write-Host 'CI passed: backend tests + frontend test/typecheck/build'
