# PowerShell 7. Uses a clean Git archive and never writes to the normal run directory.
[CmdletBinding()]
param(
    [ValidateSet('1.21.1','1.20.1','1.19.2','1.18.2')][string] $Version = '1.21.1',
    [ValidateSet('fabric','forge','neoforge')][string] $Loader = 'fabric',
    [string] $Revision,
    [switch] $CachedAssets,
    [switch] $Offline
)
$ErrorActionPreference = 'Stop'
if (($Version -eq '1.21.1' -and $Loader -eq 'forge') -or
    ($Version -ne '1.21.1' -and $Loader -eq 'neoforge')) { throw 'Unsupported loader for this version' }
if (!$Revision) { $Revision = if ($Version -eq '1.21.1') { 'main' } else { $Version } }
$root = (Resolve-Path "$PSScriptRoot/../..").Path
$commit = git -C $root rev-parse --verify --end-of-options "$Revision^{commit}"
if ($LASTEXITCODE) { throw "Unknown revision $Revision" }
$base = Join-Path $root ".smoke/client-qa/$(Get-Date -Format yyyyMMdd-HHmmss-fff)-$Version-$Loader"
New-Item -ItemType Directory -Path $base | Out-Null
$folder = Join-Path $base 'project'
git -C $root archive --format=zip -o "$base/project.zip" $commit
if ($LASTEXITCODE) { throw "Cannot archive $commit" }
[IO.Compression.ZipFile]::ExtractToDirectory("$base/project.zip", $folder)
if (!(Select-String -Path "$folder/gradle.properties" -SimpleMatch "minecraft_version=$Version" -Quiet)) {
    throw 'Revision and Minecraft version must match'
}
$commit | Set-Content "$folder/revision.txt"
$run = Join-Path $folder "$Loader/run"
New-Item -ItemType Directory -Path "$run/screenshots" | Out-Null
@'
onboardAccessibility:false
tutorialStep:none
pauseOnLostFocus:false
overrideWidth:1152
overrideHeight:720
soundCategory_master:0.0
guiScale:2
graphicsMode:0
renderDistance:4
simulationDistance:5
maxFps:50
enableVsync:false
fullscreen:false
showAutosaveIndicator:false
bobView:false
'@ | Set-Content "$run/options.txt" -Encoding ascii
& "$PSScriptRoot/Install-Probe.ps1" -Folder $folder -Version $Version
$flags = @('--console=plain','--max-workers=4',":${Loader}:runClient")
if ($Offline) { $flags += '--offline' }
if ($CachedAssets) { $flags += @('-x','downloadAssets') }
Push-Location $folder
try {
    Write-Host "Test output $run"
    & .\gradlew.bat @flags *> "$base/gradle.log"
    $result = $LASTEXITCODE
    if (Test-Path "$run/probe.log") { Get-Content "$run/probe.log" }
    if ($result -ne 0 -or !(Test-Path "$run/probe.log") -or
        (Get-Content "$run/probe.log" -Tail 1) -notmatch ' PASS$') {
        throw "Client smoke test failed. See $base/gradle.log and $run/probe.log"
    }
} finally {
    Pop-Location
}
