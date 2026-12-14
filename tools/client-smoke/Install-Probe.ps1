param([Parameter(Mandatory)][string] $Folder, [Parameter(Mandatory)][string] $Version)
$ErrorActionPreference = 'Stop'
$main = Join-Path $Folder 'common/src/main'
$java = Join-Path $main 'java/dev/cosmos/bettercombat/swingguard'
$resources = Join-Path $main 'resources'
if (!(Test-Path "$Folder/revision.txt") -or (Test-Path "$Folder/.git")) { throw "Expected a test archive" }
if ($Version -eq '1.20.1') {
    # Loom 1.4 strips JarJar metadata when remapping MixinExtras, hiding its nested bootstrap.
    $forge = "$Folder/forge/build.gradle"
    (Get-Content $forge -Raw).Replace('modLocalRuntime "io.github.llamalad7:mixinextras-forge:', 'runtimeOnly "io.github.llamalad7:mixinextras-forge:') |
        Set-Content $forge -Encoding utf8NoBOM
}
$source = Get-Content "$PSScriptRoot/ClientProbe.java" -Raw
if ($Version -in '1.18.2','1.19.2') {
    $source = $source.Replace('p.getDamageSources().playerAttack(other)', 'net.minecraft.entity.damage.DamageSource.player(other)')
}
if ($Version -eq '1.19.2') { $source = $source.Replace('0, profile)', '0, profile, null)') }
if ($Version -eq '1.18.2') {
    $source = $source.Replace('CreateWorldScreen.create(c, c.currentScreen);', 'c.setScreen(CreateWorldScreen.create(c.currentScreen));')
    $source = $source.Replace('c.options.getGuiScale().setValue(value);', 'c.options.guiScale = value;')
}
$source | Set-Content "$java/ClientProbe.java" -Encoding utf8NoBOM
$mixins = 'ClientProbeMixin','CreateWorldInvoker','ServerProbeMixin'
foreach ($name in $mixins) { Copy-Item "$PSScriptRoot/$name.java" "$java/mixin/" }
$path = "$resources/bettercombat_swing_guard.mixins.json"
$config = Get-Content $path -Raw | ConvertFrom-Json -AsHashtable
$config.client = @(($config.client + $mixins) | Select-Object -Unique)
$config | ConvertTo-Json -Depth 10 | Set-Content $path -Encoding utf8NoBOM
$attrs = "$resources/data/minecraft/weapon_attributes"
New-Item -ItemType Directory -Force -Path $attrs | Out-Null
'{"parent":"bettercombat:claymore"}' | Set-Content "$attrs/stick.json" -Encoding ascii
foreach ($loader in 'fabric','neoforge','forge') {
    if (Test-Path "$Folder/$loader/run") { 'qa' | Set-Content "$Folder/$loader/run/.client-smoke" }
}
