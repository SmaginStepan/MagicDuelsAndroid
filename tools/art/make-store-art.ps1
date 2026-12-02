# Makes the Google Play store art in art/store/: the 512x512 app icon (from the launcher icon picture,
# art/icon/originals/sigil.png) and the 1024x500 feature graphic (the sigil's middle band, mirrored so the
# blue half sits behind the mage, the mage on the left facing a warlock on the right, and the title).
#
#   make-store-art.ps1                         defaults below
#   make-store-art.ps1 -Enemy bot_45           another opponent on the right
param([string]$Hero = 'avatar_mage', [string]$Enemy = 'bot_42', [string]$Title = 'Arcane Duel')
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$res = "$root\app\src\main\res\drawable-nodpi"
$out = "$root\art\store"; New-Item -ItemType Directory -Force $out | Out-Null
$dwebp = Join-Path $PSScriptRoot 'bin\dwebp.exe'
$sigil = [System.Drawing.Bitmap]::FromFile("$root\art\icon\originals\sigil.png")

# Icon: 512x512, 32-bit PNG, full bleed (Play rounds the corners itself).
$icon = New-Object System.Drawing.Bitmap 512, 512, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($icon); $g.InterpolationMode = 'HighQualityBicubic'; $g.PixelOffsetMode = 'HighQuality'
$g.DrawImage($sigil, 0, 0, 512, 512); $g.Dispose()
$icon.Save("$out\icon-512.png", [System.Drawing.Imaging.ImageFormat]::Png); $icon.Dispose()

# Feature graphic: 1024x500, no transparency.
$W = 1024; $H = 500
$fg = New-Object System.Drawing.Bitmap $W, $H, ([System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
$g = [System.Drawing.Graphics]::FromImage($fg); $g.InterpolationMode = 'HighQualityBicubic'; $g.PixelOffsetMode = 'HighQuality'
$g.SmoothingMode = 'AntiAlias'; $g.TextRenderingHint = 'AntiAliasGridFit'
$sigil.RotateFlip([System.Drawing.RotateFlipType]::RotateNoneFlipX)
$band = [int]($sigil.Width * $H / $W)
$g.DrawImage($sigil, (New-Object System.Drawing.Rectangle 0, 0, $W, $H), (New-Object System.Drawing.Rectangle 0, ([int](($sigil.Height - $band) / 2)), $sigil.Width, $band), [System.Drawing.GraphicsUnit]::Pixel)
# Darken the sides a little so the figures stand out.
foreach ($side in 0, 1) {
    $r = if ($side -eq 0) { New-Object System.Drawing.Rectangle 0, 0, 360, $H } else { New-Object System.Drawing.Rectangle ($W - 360), 0, 360, $H }
    $c0 = [System.Drawing.Color]::FromArgb(150, 5, 4, 14); $c1 = [System.Drawing.Color]::FromArgb(0, 5, 4, 14)
    $lg = if ($side -eq 0) { New-Object System.Drawing.Drawing2D.LinearGradientBrush $r, $c0, $c1, 0.0 } else { New-Object System.Drawing.Drawing2D.LinearGradientBrush $r, $c1, $c0, 0.0 }
    $g.FillRectangle($lg, $r); $lg.Dispose()
}
function Get-Still($name) { $p = Join-Path $env:TEMP "store_$name.png"; & $dwebp -quiet "$res\$name.webp" -o $p; if ($LASTEXITCODE -ne 0) { throw "dwebp failed on $name" }; [System.Drawing.Bitmap]::FromFile($p) }
$figH = 440
$left = Get-Still $Hero; $lw = [int]($figH * $left.Width / $left.Height)
$g.DrawImage($left, 70, $H - $figH - 18, $lw, $figH); $left.Dispose()
$right = Get-Still $Enemy; $rw = [int]($figH * $right.Width / $right.Height)
$g.DrawImage($right, $W - 70 - $rw, $H - $figH - 18, $rw, $figH); $right.Dispose()
# Title: centred near the top, a soft dark glow behind light gold letters.
$font = New-Object System.Drawing.Font 'Georgia', 64, ([System.Drawing.FontStyle]::Bold), ([System.Drawing.GraphicsUnit]::Pixel)
$fmt = New-Object System.Drawing.StringFormat; $fmt.Alignment = 'Center'
$path = New-Object System.Drawing.Drawing2D.GraphicsPath
$path.AddString($Title, $font.FontFamily, [int]$font.Style, $font.Size, (New-Object System.Drawing.RectangleF 0, 34, $W, 100), $fmt)
foreach ($pw in 18, 12, 7) { $pen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(70, 0, 0, 0)), $pw; $pen.LineJoin = 'Round'; $g.DrawPath($pen, $path); $pen.Dispose() }
$grad = New-Object System.Drawing.Drawing2D.LinearGradientBrush (New-Object System.Drawing.Rectangle 0, 40, $W, 80), ([System.Drawing.Color]::FromArgb(255, 255, 244, 214)), ([System.Drawing.Color]::FromArgb(255, 232, 178, 92)), 90.0
$g.FillPath($grad, $path); $grad.Dispose(); $path.Dispose(); $g.Dispose()
$fg.Save("$out\feature-graphic.png", [System.Drawing.Imaging.ImageFormat]::Png); $fg.Dispose(); $sigil.Dispose()
"made $out\icon-512.png and $out\feature-graphic.png"
