# Where one of the app's picture sheets lives (PackArt.kt has the same rule). The animations of bots 11 and up ship
# in the enemyanims asset pack; those of bots 4 to 10, of the duel of the day's opponents (day_*), of the paid avatars and of the element packs in the
# extraanims one (each in <pack>/src/main/assets/anim/, see their build.gradle.kts). Every other picture, still
# poses included, is in app/src/main/res/drawable-nodpi. Dot-source it, then:
#   $dir = Get-SheetDir $root 'bot_30_fatal_dust'    # $root: the project folder
function Get-SheetDir([string]$Root, [string]$Name) {
    $extra = Join-Path $Root 'extraanims\src\main\assets\anim'
    if ($Name -match '^bot_(\d+)_(cast\d*|idle|fatal_\w+)$') {
        if ([int]$Matches[1] -ge 11) { return Join-Path $Root 'enemyanims\src\main\assets\anim' }
        if ([int]$Matches[1] -ge 4) { return $extra }
    }
    if ($Name -match '^avatar_(\w+?)_(cast\d*|idle|defeat|revive|fatal_\w+)$' -and $Matches[1] -ne 'mage') { return $extra }
    # The opponents of the duel of the day.
    if ($Name -match '^day_[a-z]+_(cast\d*|idle|fatal_\w+)$') { return $extra }
    if ($Name -match '^(spiked|grove|plush|stream|mech)_((orb|proj)_\w+_anim|wall_break)$') { return $extra }
    Join-Path $Root 'app\src\main\res\drawable-nodpi'
}
