# Securely store AI_API_KEY in the current Windows user environment.
# Nothing is echoed, logged, or written into the repository.
$secure = Read-Host 'Paste AI_API_KEY (input hidden), then press Enter' -AsSecureString
$bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    $key = [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
} finally {
    [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
}

if ([string]::IsNullOrWhiteSpace($key)) {
    throw 'API Key cannot be empty'
}

[Environment]::SetEnvironmentVariable('AI_API_KEY', $key.Trim(), 'User')
Write-Host "Saved AI_API_KEY to user environment (length $($key.Trim().Length))."
Write-Host "Open a new terminal, or tell me it is done and I will read it."
