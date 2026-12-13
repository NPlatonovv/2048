param(
    [switch]$Device,
    [switch]$Release
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
function Invoke-Checked([string]$Executable, [string[]]$Arguments) {
    & $Executable @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Command failed: $Executable ($LASTEXITCODE)" }
}
Push-Location "$root/server"
try {
    Invoke-Checked -Executable '.\mvnw.cmd' -Arguments @('clean', 'verify')
} finally { Pop-Location }
Push-Location "$root/android-client"
try {
    Invoke-Checked -Executable '.\gradlew.bat' -Arguments @(':game-core:test', ':app:testDebugUnitTest', ':app:assembleDebug', ':app:lintDebug')
    if ($Device) { Invoke-Checked -Executable '.\gradlew.bat' -Arguments @(':app:connectedDebugAndroidTest') }
    if ($Release) { Invoke-Checked -Executable '.\gradlew.bat' -Arguments @(':app:assembleRelease', ':app:bundleRelease', ':app:lintRelease') }
} finally { Pop-Location }
Write-Host 'All selected verification commands passed.'
