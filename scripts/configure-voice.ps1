param(
    [string]$ProjectRef = 'snvplaeaoxmuimtpxxpn',
    [string]$SecretsFile = (Join-Path $PSScriptRoot '..\.scratch\livekit-secrets.env'),
    [string]$AccessTokenFile = (Join-Path $PSScriptRoot '..\.scratch\supabase-access-token.txt')
)
$ErrorActionPreference = 'Stop'
if ($ProjectRef -notmatch '^[a-z]{20}$') { throw 'Invalid Supabase project reference' }
$values = @{}
foreach ($line in [IO.File]::ReadAllLines((Resolve-Path -LiteralPath $SecretsFile))) {
    if ([string]::IsNullOrWhiteSpace($line) -or $line.TrimStart().StartsWith('#')) { continue }
    $pair = $line.Split('=', 2)
    if ($pair.Count -ne 2 -or $pair[0] -notin @('LIVEKIT_URL','LIVEKIT_API_KEY','LIVEKIT_API_SECRET')) { throw 'Only LiveKit URL, API key and API secret belong in the secrets file' }
    $values[$pair[0]] = $pair[1].Trim().Trim('"').Trim("'")
}
foreach ($name in @('LIVEKIT_URL','LIVEKIT_API_KEY','LIVEKIT_API_SECRET')) {
    if ([string]::IsNullOrWhiteSpace($values[$name])) { throw "Fill $name locally before running this script" }
}
if ($values['LIVEKIT_URL'] -notmatch '^wss://[a-z0-9-]+\.livekit\.cloud/?$') { throw 'Expected the free LiveKit Cloud project URL' }
if ($values['LIVEKIT_API_SECRET'].Length -lt 20) { throw 'LiveKit API secret appears incomplete' }
$previousToken = $env:SUPABASE_ACCESS_TOKEN
try {
    if (Test-Path -LiteralPath $AccessTokenFile) {
        $env:SUPABASE_ACCESS_TOKEN = [IO.File]::ReadAllText((Resolve-Path -LiteralPath $AccessTokenFile)).Trim()
        if ($env:SUPABASE_ACCESS_TOKEN -notmatch '^sbp_[a-zA-Z0-9]+$') { throw 'Supabase access token appears invalid' }
    }
    # CLI uploads the env file directly. Neither keys nor tokens are echoed or placed in arguments.
    & npx.cmd --yes supabase secrets set --project-ref $ProjectRef --env-file $SecretsFile --yes
    if ($LASTEXITCODE -ne 0) { throw 'Supabase rejected the secret configuration. Check the project-owner account.' }
    Write-Output 'LiveKit server secrets configured. No keys were embedded in the APK.'
} finally {
    $env:SUPABASE_ACCESS_TOKEN = $previousToken
}
