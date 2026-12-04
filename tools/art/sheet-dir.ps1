# Where one of the app's picture sheets lives. The casts, idle loops and fatality clips of bots 11 and up ship in
# the enemyanims asset pack (enemyanims/build.gradle.kts), in enemyanims/src/main/assets/anim/ once that folder
# exists; every other picture is in app/src/main/res/drawable-nodpi. Dot-source it, then:
#   $dir = Get-SheetDir $root 'bot_30_fatal_dust'    # $root: the project folder
function Get-SheetDir([string]$Root, [string]$Name) {
    $pack = Join-Path $Root 'enemyanims\src\main\assets\anim'
    if ((Test-Path $pack) -and $Name -match '^bot_(\d+)_(cast\d*|idle|fatal_\w+)$' -and [int]$Matches[1] -ge 11) { $pack }
    else { Join-Path $Root 'app\src\main\res\drawable-nodpi' }
}
