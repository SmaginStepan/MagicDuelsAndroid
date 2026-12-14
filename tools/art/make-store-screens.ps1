# Makes the store screenshots: each raw emulator screenshot (art/store/screenshots/raw/*.png, 1080x2400)
# framed under a caption. Google Play (art/store/screenshots/, the default) takes phone screenshots only in
# 16:9 or 9:16, so the raw 20:9 shots go on a 1080x1920 canvas. The App Store wants the iPhone screen size:
# 1206x2622 (iPhone with Dynamic Island, medium screen), where the shots are shown whole (-Full).
#
#   make-store-screens.ps1                                                       Google Play
#   make-store-screens.ps1 -Width 1206 -Height 2622 -Full -Out art\store\appstore    App Store
param([string]$Raw = '', [string]$Out = '', [int]$Width = 1080, [int]$Height = 1920, [switch]$Full)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
if (-not $Raw) { $Raw = "$root\art\store\screenshots\raw" }
if (-not $Out) { $Out = "$root\art\store\screenshots" }

# Frames: raw file names; Crop: the part of each raw shot to show (x, y, width, height), the whole screen if absent.
# The gameplay shots come from a debug build started with `--ez storeShots true` (MainActivity), which plays
# every shot and match in slow motion so `adb exec-out screencap` catches the effects mid-flight.
# $field: the rival, the field and your health bar, without the spell grid, so the effects show bigger.
$field = @(0, 0, 1080, 1556)
$shots = @(
    @{ Name = '1-duel';      Title = 'Duel rival mages';      Sub = 'Hurl fire, water, earth and air';       Frames = @('shoot') },
    @{ Name = '2-match';     Title = 'Match three to strike'; Sub = 'Line up three globes and they explode'; Frames = @('blast') },
    @{ Name = '3-strike';    Title = 'Strike your rival';     Sub = 'Every explosion hits the enemy mage';   Frames = @('lightning'); Crop = $field },
    @{ Name = '4-chain';     Title = 'Chain reactions';       Sub = 'Chain explosions for double damage';    Frames = @('chain'); Crop = $field },
    @{ Name = '5-elements';  Title = 'Four elements';         Sub = 'Soak, scorch, crush and shock';         Frames = @('splash'); Crop = $field },
    @{ Name = '6-outsmart';  Title = 'Outsmart every mage';   Sub = 'Set up the blast before they do';       Frames = @('rocks') },
    @{ Name = '7-victory';   Title = 'Climb the ladder';      Sub = 'Every rival faster and tougher';        Frames = @('victory') },
    @{ Name = '8-shop';      Title = 'Unlock new powers';     Sub = 'Avatars, element packs and fatalities'; Frames = @('shop') }
)

# Every size below is for the 1080 px wide canvas, scaled by $u for other widths.
$CW = $Width; $CH = $Height; $u = $CW / 1080.0; $top = 280 * $u; $bottom = 40 * $u; $gap = 40 * $u
function New-RoundRect([float]$x, [float]$y, [float]$rw, [float]$rh, [float]$rad) {
    $p = New-Object System.Drawing.Drawing2D.GraphicsPath; $d = 2 * $rad
    $p.AddArc($x, $y, $d, $d, 180, 90); $p.AddArc($x + $rw - $d, $y, $d, $d, 270, 90)
    $p.AddArc($x + $rw - $d, $y + $rh - $d, $d, $d, 0, 90); $p.AddArc($x, $y + $rh - $d, $d, $d, 90, 90)
    $p.CloseFigure(); $p
}
$titleFont = New-Object System.Drawing.Font 'Georgia', (80 * $u), ([System.Drawing.FontStyle]::Bold), ([System.Drawing.GraphicsUnit]::Pixel)
$subFont = New-Object System.Drawing.Font 'Georgia', (42 * $u), ([System.Drawing.FontStyle]::Regular), ([System.Drawing.GraphicsUnit]::Pixel)
$center = New-Object System.Drawing.StringFormat; $center.Alignment = 'Center'

foreach ($s in $shots) {
    $bmp = New-Object System.Drawing.Bitmap $CW, $CH, ([System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode = 'HighQualityBicubic'; $g.PixelOffsetMode = 'HighQuality'; $g.SmoothingMode = 'AntiAlias'; $g.TextRenderingHint = 'AntiAliasGridFit'
    # Background: the game's night purple, lighter at the top behind the caption.
    $bg = New-Object System.Drawing.Drawing2D.LinearGradientBrush (New-Object System.Drawing.Rectangle 0, 0, $CW, $CH), ([System.Drawing.Color]::FromArgb(255, 46, 30, 86)), ([System.Drawing.Color]::FromArgb(255, 10, 8, 24)), 90.0
    $g.FillRectangle($bg, 0, 0, $CW, $CH); $bg.Dispose()
    # Caption: light gold title with a dark glow, lavender line under it.
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $path.AddString($s.Title, $titleFont.FontFamily, [int]$titleFont.Style, $titleFont.Size, (New-Object System.Drawing.RectangleF 0, (56 * $u), $CW, (110 * $u)), $center)
    foreach ($pw in 18, 11, 6) { $pen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(80, 0, 0, 0)), ($pw * $u); $pen.LineJoin = 'Round'; $g.DrawPath($pen, $path); $pen.Dispose() }
    $gold = New-Object System.Drawing.Drawing2D.LinearGradientBrush (New-Object System.Drawing.Rectangle 0, ([int](60 * $u)), $CW, ([int](96 * $u))), ([System.Drawing.Color]::FromArgb(255, 255, 244, 214)), ([System.Drawing.Color]::FromArgb(255, 232, 178, 92)), 90.0
    $g.FillPath($gold, $path); $gold.Dispose(); $path.Dispose()
    $lav = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 206, 196, 236))
    $g.DrawString($s.Sub, $subFont, $lav, (New-Object System.Drawing.RectangleF 0, (172 * $u), $CW, (60 * $u)), $center); $lav.Dispose()
    # The screenshots, stacked and centred in the space under the caption, with rounded corners and a gold edge.
    $frames = @($s.Frames); $crop = if ($s.Crop -and -not $Full) { $s.Crop } else { @(0, 0, 1080, 2400) }
    $areaH = $CH - $top - $bottom - $gap * ($frames.Count - 1)
    $fh = [float]($areaH / $frames.Count); $fw = $fh * $crop[2] / $crop[3]
    if ($fw -gt $CW - 120 * $u) { $fw = $CW - 120 * $u; $fh = $fw * $crop[3] / $crop[2] }
    $y = $top + ($areaH - $fh * $frames.Count) / 2
    foreach ($f in $frames) {
        $img = [System.Drawing.Bitmap]::FromFile((Join-Path $Raw "$f.png"))
        $x = ($CW - $fw) / 2
        foreach ($k in 1..6) { $sh = New-RoundRect ($x - 2 * $k * $u) ($y + (10 - 2 * $k) * $u) ($fw + 4 * $k * $u) ($fh + 4 * $k * $u) ((36 + 2 * $k) * $u); $b = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(22, 0, 0, 0)); $g.FillPath($b, $sh); $b.Dispose(); $sh.Dispose() }
        $rr = New-RoundRect $x $y $fw $fh (36 * $u)
        $g.SetClip($rr)
        $g.DrawImage($img, (New-Object System.Drawing.RectangleF $x, $y, $fw, $fh), (New-Object System.Drawing.RectangleF $crop[0], $crop[1], $crop[2], $crop[3]), [System.Drawing.GraphicsUnit]::Pixel)
        $g.ResetClip()
        $edge = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(210, 232, 178, 92)), (4 * $u); $g.DrawPath($edge, $rr); $edge.Dispose(); $rr.Dispose()
        $img.Dispose(); $y += $fh + $gap
    }
    $g.Dispose()
    New-Item -ItemType Directory -Force $Out | Out-Null
    $bmp.Save((Join-Path $Out "$($s.Name).png"), [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
}
"made $($shots.Count) screenshots in $Out"
