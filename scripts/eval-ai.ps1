# AI 助手评测：读取 docs/ai-eval-cases.json，逐条调用 /api/ai/chat
# 用法：powershell -File scripts/eval-ai.ps1 -BaseUrl http://127.0.0.1:8082
param(
    [string]$BaseUrl = 'http://127.0.0.1:8082',
    [string]$CasesPath = 'docs/ai-eval-cases.json'
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$cases = Get-Content (Join-Path $root $CasesPath) -Raw -Encoding UTF8 | ConvertFrom-Json

$results = @()
$latencies = @()
foreach ($case in $cases) {
    $watch = [System.Diagnostics.Stopwatch]::StartNew()
    try {
        $body = @{ message = $case.message } | ConvertTo-Json -Compress
        $bodyBytes = [System.Text.Encoding]::UTF8.GetBytes($body)
        $client = New-Object System.Net.WebClient
        $client.Headers.Add('Content-Type', 'application/json; charset=utf-8')
        $rawBytes = $client.UploadData("$BaseUrl/api/ai/chat", 'POST', $bodyBytes)
        $jsonText = [System.Text.Encoding]::UTF8.GetString($rawBytes)
        $response = $jsonText | ConvertFrom-Json
        $watch.Stop()
        $latency = $watch.ElapsedMilliseconds
        $latencies += $latency

        $actions = @($response.data.actions)
        $expectedActions = @($case.expectedAction -split '\|')
        $actionOk = $false
        foreach ($expected in $expectedActions) {
            if ([string]::IsNullOrEmpty($expected)) {
                if ($actions.Count -eq 0) { $actionOk = $true }
            } elseif ($actions -contains $expected) {
                $actionOk = $true
            }
        }
        $keywordOk = [string]::IsNullOrEmpty($case.expectedKeyword) -or
            ($response.data.reply -like "*$($case.expectedKeyword)*")
        $passed = $response.code -eq 0 -and $actionOk -and $keywordOk

        $results += [pscustomobject]@{
            id = $case.id
            category = $case.category
            message = $case.message
            expectedAction = $case.expectedAction
            expectedKeyword = $case.expectedKeyword
            passed = $passed
            latencyMs = $latency
            source = $response.data.source
            actions = ($actions -join ',')
            reply = $response.data.reply
        }
    } catch {
        $watch.Stop()
        $results += [pscustomobject]@{
            id = $case.id
            category = $case.category
            message = $case.message
            expectedAction = $case.expectedAction
            expectedKeyword = $case.expectedKeyword
            passed = $false
            latencyMs = $watch.ElapsedMilliseconds
            source = 'error'
            actions = ''
            reply = $_.Exception.Message
        }
    }
}

$total = $results.Count
$passedCount = @($results | Where-Object { $_.passed }).Count
$accuracy = if ($total -eq 0) { 0 } else { [math]::Round($passedCount * 100.0 / $total, 1) }
$sorted = $latencies | Sort-Object
$p95 = if ($sorted.Count -eq 0) { 0 } else { $sorted[[math]::Min($sorted.Count - 1, [math]::Floor($sorted.Count * 0.95))] }

$results | Format-Table id, category, passed, latencyMs, actions -AutoSize
Write-Host ""
Write-Host "Total: $total   Passed: $passedCount   Accuracy: $accuracy%   P95: $p95 ms"

$outputDir = Join-Path $root 'output'
New-Item -ItemType Directory -Force $outputDir | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$outputFile = Join-Path $outputDir "ai-eval-$stamp.json"
$summary = [pscustomobject]@{
    createdAt = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss')
    baseUrl = $BaseUrl
    total = $total
    passed = $passedCount
    accuracy = $accuracy
    p95LatencyMs = $p95
    results = $results
}
$summary | ConvertTo-Json -Depth 5 | Set-Content $outputFile -Encoding UTF8
Write-Host "Saved: $outputFile"
