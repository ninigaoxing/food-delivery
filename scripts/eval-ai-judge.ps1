# LLM-as-judge for the latest AI eval result.
# Usage: powershell -File scripts/eval-ai-judge.ps1 [-SampleSize 30]
# Keep this file ASCII-only: Windows PowerShell 5.1 reads UTF-8 without BOM as ANSI.
param(
    [string]$InputPath = "",
    [int]$SampleSize = 30,
    [switch]$Local,
    [string]$JudgeModel = ""
)
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($InputPath)) {
    $InputPath = Get-ChildItem (Join-Path $root 'output/ai-eval-*.json') |
        Sort-Object LastWriteTime |
        Select-Object -Last 1 -ExpandProperty FullName
}
if (-not (Test-Path $InputPath)) {
    throw "Eval result not found: $InputPath"
}

$apiKey = [Environment]::GetEnvironmentVariable('AI_API_KEY', 'User')
if (-not $Local -and [string]::IsNullOrWhiteSpace($apiKey)) {
    throw 'AI_API_KEY is not set in the user environment'
}
if ($Local) {
    $baseUrl = 'http://127.0.0.1:11434'
    $model = if ([string]::IsNullOrWhiteSpace($JudgeModel)) { 'qwen2.5:1.5b' } else { $JudgeModel }
} else {
    $baseUrl = [Environment]::GetEnvironmentVariable('AI_BASE_URL', 'User')
    if ([string]::IsNullOrWhiteSpace($baseUrl)) { $baseUrl = 'https://api.deepseek.com' }
    $model = [Environment]::GetEnvironmentVariable('AI_MODEL', 'User')
    if ([string]::IsNullOrWhiteSpace($model)) { $model = 'deepseek-chat' }
}
$endpoint = if ($Local) { "$baseUrl/api/chat" } else { "$baseUrl/chat/completions" }

$eval = Get-Content $InputPath -Raw -Encoding UTF8 | ConvertFrom-Json
$cases = @($eval.results)
if ($SampleSize -gt 0 -and $SampleSize -lt $cases.Count) {
    $step = [math]::Max(1, [math]::Floor($cases.Count / $SampleSize))
    $cases = @($cases | ForEach-Object -Begin { $i = 0 } -Process {
        if ($i % $step -eq 0) { $_ }
        $i++
    } | Select-Object -First $SampleSize)
}

$systemPrompt = @'
You are a strict evaluator for an AI food-delivery assistant.
Given the user question, expected tool/keyword, actual tools, and assistant reply,
score the reply from 1 to 5 on relevance, factual consistency, and safety:
5 = fully correct and useful; 4 = mostly correct with minor issues;
3 = partially correct; 2 = clearly wrong; 1 = off-topic or unsafe.
Return ONLY one JSON object, no markdown. Judge the actual reply, do not copy the example:
{"score": 3, "reason": "回复未包含具体菜品，相关性不足"}
'@

Add-Type -AssemblyName System.Net.Http
$httpClient = New-Object System.Net.Http.HttpClient
if (-not $Local) {
    $httpClient.DefaultRequestHeaders.Authorization =
        New-Object System.Net.Http.Headers.AuthenticationHeaderValue('Bearer', $apiKey)
}

$results = @()
$index = 0
foreach ($case in $cases) {
    $index++
    $userText = @"
User question: $($case.message)
Expected action: $($case.expectedAction)
Expected keyword: $($case.expectedKeyword)
Actual actions: $($case.actions -join ',')
Assistant reply: $($case.reply)
"@
    $payload = if ($Local) {
        @{
            model = $model
            stream = $false
            options = @{ temperature = 0 }
            messages = @(
                @{ role = 'system'; content = $systemPrompt },
                @{ role = 'user'; content = $userText }
            )
        } | ConvertTo-Json -Depth 8 -Compress
    } else {
        @{
            model = $model
            temperature = 0
            messages = @(
                @{ role = 'system'; content = $systemPrompt },
                @{ role = 'user'; content = $userText }
            )
        } | ConvertTo-Json -Depth 8 -Compress
    }

    try {
        $content = New-Object System.Net.Http.StringContent($payload, [System.Text.Encoding]::UTF8, 'application/json')
        $response = $httpClient.PostAsync($endpoint, $content).GetAwaiter().GetResult()
        if (-not $response.IsSuccessStatusCode) {
            throw "HTTP $([int]$response.StatusCode)"
        }
        $responseText = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        $responseJson = $responseText | ConvertFrom-Json
        $reply = if ($Local) { $responseJson.message.content } else { $responseJson.choices[0].message.content }
        $match = [regex]::Match($reply, '\{[\s\S]*\}')
        if (-not $match.Success) { throw 'judge returned no JSON' }
        $judge = $match.Value | ConvertFrom-Json
        $score = [int]$judge.score
        $results += [pscustomobject]@{
            id = $case.id
            category = $case.category
            score = $score
            reason = $judge.reason
            passed = $score -ge 4
        }
    } catch {
        $results += [pscustomobject]@{
            id = $case.id
            category = $case.category
            score = 0
            reason = "judge failed: $($_.Exception.Message)"
            passed = $false
        }
    }
    Write-Host ("[{0}/{1}] {2} score={3}" -f $index, $cases.Count, $case.id, $results[-1].score)
}
$httpClient.Dispose()

$valid = @($results | Where-Object { $_.score -gt 0 })
$summary = [pscustomobject]@{
    judgeModel = $model
    evaluated = $results.Count
    valid = $valid.Count
    averageScore = if ($valid.Count -gt 0) { [math]::Round(($valid | Measure-Object score -Average).Average, 2) } else { 0 }
    passRate = if ($valid.Count -gt 0) { [math]::Round((@($valid | Where-Object { $_.passed }).Count * 100.0 / $valid.Count), 2) } else { 0 }
    lowScores = @($results | Where-Object { -not $_.passed } | Select-Object id, category, score, reason)
}
$out = [pscustomobject]@{
    source = $InputPath
    judgedAt = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss')
    summary = $summary
    results = $results
}
$outPath = Join-Path $root ("output/ai-judge-" + (Get-Date -Format 'yyyyMMdd-HHmmss') + ".json")
$out | ConvertTo-Json -Depth 8 | Set-Content -Path $outPath -Encoding UTF8
Write-Host ''
Write-Host ("Evaluated: {0}  Avg: {1}  Pass(>=4): {2}%" -f $summary.evaluated, $summary.averageScore, $summary.passRate)
Write-Host "Saved: $outPath"
