# Makes the small still pictures of the element packs' globes and shots (<pack>_orb_<element>_still.webp and
# <pack>_proj_<element>_still.webp in app/src/main/res/drawable-nodpi): the first frame of each animation sheet
# in the extraanims asset pack. They ship in the app and are drawn until that pack is downloaded (Art.kt), and
# they also tell the game which elements a pack has art for, so every sheet needs its still.
#
#   pack-stills.ps1                  all packs
#   pack-stills.ps1 -Only grove      one pack
param([string]$Only = '*')
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$in = Join-Path $root 'extraanims\src\main\assets\anim'
$out = Join-Path $root 'app\src\main\res\drawable-nodpi'
$cwebp = Join-Path $PSScriptRoot 'bin\cwebp.exe'; $dwebp = Join-Path $PSScriptRoot 'bin\dwebp.exe'
Add-Type -AssemblyName System.Drawing
foreach ($f in Get-ChildItem $in -Filter "${Only}_*_anim.webp") {
    if ($f.BaseName -notmatch '^[a-z]+_(orb|proj)_[a-z]+_anim$') { continue }
    $png = Join-Path $env:TEMP "still_$($f.BaseName).png"
    & $dwebp -quiet $f.FullName -o $png; if ($LASTEXITCODE -ne 0) { throw "dwebp failed on $($f.Name)" }
    $img = [System.Drawing.Image]::FromFile($png); $w = [int]($img.Width / 6); $h = [int]($img.Height / 4); $img.Dispose()   # Art.ANIM_COLS x ANIM_ROWS
    $still = Join-Path $out ($f.BaseName -replace '_anim$', '_still.webp')
    & $cwebp -quiet -q 92 -alpha_q 100 -crop 0 0 $w $h $png -o $still; if ($LASTEXITCODE -ne 0) { throw "cwebp failed on $($f.Name)" }
    Remove-Item $png
    "$(Split-Path $still -Leaf)  ${w}x$h  $((Get-Item $still).Length) bytes"
}
