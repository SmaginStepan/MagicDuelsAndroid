# Makes the store videos in art/store/video/: real gameplay recorded from a debug build on the emulator
# (StoreVideoActivity.kt plays its scenes frame by frame), cut together with captions, the game's own
# sounds and an end card.
#   appstore-preview.mp4   886x1920, 30 fps, 15-30 s: the App Store's app preview for iPhone
#   googleplay-video.mp4   1080x1920, 60 fps: upload it to YouTube and give Play Console its link
#
#   make-store-video.ps1 -Work C:\some\temp\folder                 records both, then edits both
#   make-store-video.ps1 -Work C:\some\temp\folder -Scenes duel   records only that scene again, then edits
#   make-store-video.ps1 -Work C:\some\temp\folder -SkipRecord     only edits what was recorded there
#
# Before recording: start the emulator, turn its media volume down (the game plays its sounds while it
# records), and install a debug build with applicationId suffix .video (so it installs next to the Play
# copy). Needs ffmpeg on the PATH.
param([Parameter(Mandatory = $true)][string]$Work, [string]$Serial = 'emulator-5554', [ValidateSet('appstore', 'googleplay', 'both')][string]$Only = 'both',
    [string[]]$Scenes, [int]$Fps = 60, [switch]$SkipRecord)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$inv = [System.Globalization.CultureInfo]::InvariantCulture
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$raw = "$root\app\src\main\res\raw"
$out = "$root\art\store\video"; New-Item -ItemType Directory -Force $out, $Work | Out-Null
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$app = 'com.an0obis.magicduel.video'

# The cut: each clip is a recorded scene from second From to To, crossfaded over $fade. Clips with the same
# Title in a row share one caption. The victory ends just before its "Finish him!" button. Apple wants anything that is bought to say so, hence the Sub of the looks.
$fade = 0.3
$clips = @(
    @{ Scene = 'duel';    From = 0.0; To = 3.3; Title = 'Duel rival mages';       Sub = 'Hurl fire, water, earth and air' },
    @{ Scene = 'match';   From = 0.0; To = 1.7; Title = 'Match three to strike';  Sub = 'Tap a spell to send it down its lane' },
    @{ Scene = 'match';   From = 3.3; To = 6.1; Title = 'Match three to strike';  Sub = 'Tap a spell to send it down its lane' },
    @{ Scene = 'chain';   From = 0.0; To = 4.3; Title = 'Chain reactions';        Sub = 'Each explosion hits harder' },
    @{ Scene = 'walls';   From = 0.0; To = 3.9; Title = 'Raise magic walls';      Sub = 'Stop the enemy''s next shot' },
    @{ Scene = 'dwarf';   From = 0.0; To = 2.8; Title = 'Unlock new looks';       Sub = 'With daily essence or in-app purchases' },
    @{ Scene = 'witch';   From = 0.0; To = 2.8; Title = 'Unlock new looks';       Sub = 'With daily essence or in-app purchases' },
    @{ Scene = 'victory'; From = 0.0; To = 4.15; Title = 'Climb the ladder';       Sub = 'Every rival faster and tougher' }
)
$endCard = 2.3

# Top: room above the duel for the caption, in pixels (the game's own background fills it).
$videos = @(
    @{ Name = 'appstore';   File = 'appstore-preview.mp4'; W = 886;  H = 1920; Top = 225; Bottom = 24; Rate = 30
       # App Store: H.264 High, level 4.0 at most, 10-12 Mbps.
       Video = '-profile:v', 'high', '-level', '4.0', '-b:v', '11.5M', '-maxrate', '14M', '-bufsize', '28M' },
    @{ Name = 'googleplay'; File = 'googleplay-video.mp4'; W = 1080; H = 1920; Top = 225; Bottom = 24; Rate = 60
       Video = '-profile:v', 'high', '-crf', '10' }
) | Where-Object { $Only -eq 'both' -or $_.Name -eq $Only }

function Format-Num([double]$x) { $x.ToString('0.#####', $inv) }
function Invoke-Tool([string]$exe) { & $exe @args; if ($LASTEXITCODE -ne 0) { throw "$exe failed ($LASTEXITCODE)" } }

# ---- recording ----
function Save-Scenes($v) {
    $dir = "$Work\$($v.Name)"; New-Item -ItemType Directory -Force $dir | Out-Null
    $names = @(if ($Scenes) { $Scenes } else { $clips | ForEach-Object { $_.Scene } | Select-Object -Unique })
    & $adb -s $Serial shell am force-stop $app | Out-Null
    & $adb -s $Serial logcat -c
    & $adb -s $Serial forward tcp:5599 localabstract:storevideo | Out-Null
    & $adb -s $Serial shell am start -n "$app/com.an0obis.magicduel.StoreVideoActivity" --es scenes ($names -join ',') --ei w $v.W --ei h $v.H --ei fps $Fps --ei top $v.Top --ei bottom $v.Bottom | Out-Null
    foreach ($n in $names) {
        $frames = 0
        for ($i = 0; $i -lt 120 -and -not $frames; $i++) {
            $log = (& $adb -s $Serial logcat -d -s 'StoreVideo:*') -join "`n"
            if ($log -match 'FAILED') { throw $log }
            if ($log -match "READY $n (\d+)") { $frames = [int]$Matches[1] } else { Start-Sleep -Milliseconds 500 }
        }
        if (-not $frames) { throw "scene $n never got ready" }
        # Kept as lossless RGB: the only conversion to video colours is the final one.
        Invoke-Tool ffmpeg -v error -y -f rawvideo -pix_fmt rgba -s "$($v.W)x$($v.H)" -r $Fps -i 'tcp://127.0.0.1:5599' '-frames:v' $frames '-c:v' libx264rgb -preset ultrafast -qp 0 "$dir\$n.mkv"
        "recorded $($v.Name) $n ($frames frames)"
    }
    Start-Sleep 1
    $log = (& $adb -s $Serial logcat -d -s 'StoreVideo:*') -join "`n"
    foreach ($n in $names) { [regex]::Match($log, "(?s)READY $n .*?DONE $n").Value | Set-Content -Encoding ascii "$dir\$n.log" }
    if ($log -match 'gave up') { Write-Warning ($log -split "`n" -match 'gave up' -join "`n") }
}

# ---- captions and the end card (the look of the store screenshots, make-store-screens.ps1) ----
$center = New-Object System.Drawing.StringFormat; $center.Alignment = 'Center'
function New-Canvas($bmp) { $g = [System.Drawing.Graphics]::FromImage($bmp); $g.InterpolationMode = 'HighQualityBicubic'; $g.PixelOffsetMode = 'HighQuality'; $g.SmoothingMode = 'AntiAlias'; $g.TextRenderingHint = 'AntiAliasGridFit'; $g }
function Add-Title($g, [string]$t, [float]$size, [float]$y, [int]$W) {
    $font = New-Object System.Drawing.Font 'Georgia', $size, ([System.Drawing.FontStyle]::Bold), ([System.Drawing.GraphicsUnit]::Pixel)
    $path = New-Object System.Drawing.Drawing2D.GraphicsPath
    $path.AddString($t, $font.FontFamily, [int]$font.Style, $size, (New-Object System.Drawing.RectangleF 0, $y, $W, ($size * 1.4)), $center)
    foreach ($k in 0.22, 0.14, 0.075) { $pen = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(80, 0, 0, 0)), ($size * $k); $pen.LineJoin = 'Round'; $g.DrawPath($pen, $path); $pen.Dispose() }
    $gold = New-Object System.Drawing.Drawing2D.LinearGradientBrush (New-Object System.Drawing.RectangleF 0, $y, $W, ($size * 1.25)), ([System.Drawing.Color]::FromArgb(255, 255, 244, 214)), ([System.Drawing.Color]::FromArgb(255, 232, 178, 92)), 90.0
    $g.FillPath($gold, $path); $gold.Dispose(); $path.Dispose(); $font.Dispose()
}
function Add-Line($g, [string]$t, [float]$size, [float]$y, [int]$W, [int]$alpha = 255) {
    $font = New-Object System.Drawing.Font 'Georgia', $size, ([System.Drawing.FontStyle]::Regular), ([System.Drawing.GraphicsUnit]::Pixel)
    $b = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb($alpha, 206, 196, 236))
    $g.DrawString($t, $font, $b, (New-Object System.Drawing.RectangleF 0, $y, $W, ($size * 1.6)), $center); $b.Dispose(); $font.Dispose()
}
function Save-Caption($v, [string]$title, [string]$sub, [string]$file) {
    $bmp = New-Object System.Drawing.Bitmap $v.W, 220, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = New-Canvas $bmp; $g.Clear([System.Drawing.Color]::Transparent)
    Add-Title $g $title 70 34 $v.W
    Add-Line $g $sub 36 128 $v.W
    $g.Dispose(); $bmp.Save($file, [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
}
function Save-EndCard($v, [string]$file) {
    $W = $v.W; $H = $v.H
    $bmp = New-Object System.Drawing.Bitmap $W, $H, ([System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
    $g = New-Canvas $bmp
    $bg = New-Object System.Drawing.Drawing2D.LinearGradientBrush (New-Object System.Drawing.Rectangle 0, 0, $W, $H), ([System.Drawing.Color]::FromArgb(255, 46, 30, 86)), ([System.Drawing.Color]::FromArgb(255, 10, 8, 24)), 90.0
    $g.FillRectangle($bg, 0, 0, $W, $H); $bg.Dispose()
    $s = 460; $x = ($W - $s) / 2; $y = 520; $r = 100
    $p = New-Object System.Drawing.Drawing2D.GraphicsPath
    $p.AddArc($x, $y, 2 * $r, 2 * $r, 180, 90); $p.AddArc($x + $s - 2 * $r, $y, 2 * $r, 2 * $r, 270, 90); $p.AddArc($x + $s - 2 * $r, $y + $s - 2 * $r, 2 * $r, 2 * $r, 0, 90); $p.AddArc($x, $y + $s - 2 * $r, 2 * $r, 2 * $r, 90, 90); $p.CloseFigure()
    $icon = [System.Drawing.Bitmap]::FromFile("$root\art\store\icon-512.png")
    $tb = New-Object System.Drawing.TextureBrush $icon; $tb.TranslateTransform($x, $y); $tb.ScaleTransform($s / 512, $s / 512); $g.FillPath($tb, $p); $tb.Dispose(); $icon.Dispose()
    $edge = New-Object System.Drawing.Pen ([System.Drawing.Color]::FromArgb(210, 232, 178, 92)), 4; $g.DrawPath($edge, $p); $edge.Dispose(); $p.Dispose()
    Add-Title $g 'Arcane Duel' 116 1040 $W
    Add-Line $g 'Clash of Elements' 52 1200 $W
    # The launch sounds are CC BY 4.0 (audio/SOUNDS.md): the credit has to stay.
    Add-Line $g 'Spell launch sounds by leohpaz, CC BY 4.0' 24 1850 $W 150
    $g.Dispose(); $bmp.Save($file, [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
}

# ---- editing ----
function Get-SoundFile([string]$fx, [int]$variant) {
    $name = 'sfx_' + $fx.ToLowerInvariant()
    foreach ($n in $name, "${name}_$($variant + 1)") { foreach ($e in 'ogg', 'wav') { if (Test-Path "$raw\$n.$e") { return "$raw\$n.$e" } } }
    throw "no sound file for $fx $variant"
}
function Save-Video($v) {
    $dir = "$Work\$($v.Name)"
    $all = @($clips) + @{ Scene = 'end'; From = 0.0; To = $endCard }
    # Where each clip starts in the video.
    $t = 0.0; foreach ($c in $all) { $c.Start = $t; $c.Len = $c.To - $c.From; $t += $c.Len - $fade }
    $total = $t + $fade
    Save-EndCard $v "$dir\end.png"

    $in = New-Object System.Collections.Generic.List[string]; $f = New-Object System.Collections.Generic.List[string]; $n = 0
    foreach ($c in $all) {
        if ($c.Scene -eq 'end') { $in.AddRange([string[]]('-loop', '1', '-framerate', "$Fps", '-t', (Format-Num $endCard), '-i', "$dir\end.png")) }
        else { $in.AddRange([string[]]('-i', "$dir\$($c.Scene).mkv")) }
        $f.Add("[$n`:v]trim=$(Format-Num $c.From):$(Format-Num $c.To),setpts=PTS-STARTPTS,fps=$Fps,format=gbrp,settb=AVTB[c$n]"); $n++
    }
    $last = 'c0'
    for ($i = 1; $i -lt $all.Count; $i++) { $f.Add("[$last][c$i]xfade=transition=fade:duration=$fade`:offset=$(Format-Num $all[$i].Start)[x$i]"); $last = "x$i" }
    # Captions, one per run of clips with the same title.
    $caps = @(); foreach ($c in $clips) { if ($caps.Count -and $caps[-1].Title -eq $c.Title) { $caps[-1].End = $c.Start + $c.Len } else { $caps += @{ Title = $c.Title; Sub = $c.Sub; Start = $c.Start; End = $c.Start + $c.Len } } }
    $k = 0
    foreach ($c in $caps) {
        $png = "$dir\caption$k.png"; Save-Caption $v $c.Title $c.Sub $png
        # In once the last caption is out, so two never show through each other.
        $from = if ($k) { $c.Start + $fade / 2 } else { 0.0 }; $len = $c.End - $fade / 2 - $from
        $in.AddRange([string[]]('-loop', '1', '-framerate', "$Fps", '-t', (Format-Num $len), '-i', $png))
        $fadeIn = if ($k) { 'fade=in:st=0:d=0.2:alpha=1,' } else { '' }
        $f.Add("[$n`:v]format=rgba,${fadeIn}fade=out:st=$(Format-Num ($len - 0.15)):d=0.15:alpha=1,setpts=PTS+$(Format-Num $from)/TB[k$k]")
        $f.Add("[$last][k$k]overlay=0:0:format=gbrp:eof_action=pass[o$k]"); $last = "o$k"; $n++; $k++
    }
    $f.Add("[$last]fps=$($v.Rate),scale=out_color_matrix=bt709:out_range=tv,format=yuv420p,setparams=color_primaries=bt709:color_trc=bt709:colorspace=bt709:range=tv[v]")

    # The sounds the game played, at their frames; a tail rings on over the next clip.
    $mix = @()
    foreach ($scene in ($clips | ForEach-Object { $_.Scene } | Select-Object -Unique)) { foreach ($line in (Get-Content "$dir\$scene.log")) {
        if ($line -notmatch 'SOUND (\d+) (\w+) (\d+) ([\d.]+) ([\d.]+)') { continue }
        $at = [int]$Matches[1] / $Fps; $file = Get-SoundFile $Matches[2] ([int]$Matches[3]); $vol = $Matches[4]; $rate = [double]::Parse($Matches[5], $inv)
        foreach ($c in $clips) {
            if ($c.Scene -ne $scene -or $at -lt $c.From -or $at -ge $c.To) { continue }
            $in.AddRange([string[]]('-i', $file))
            $ms = [int](1000 * ($c.Start + $at - $c.From))
            $f.Add("[$n`:a]aformat=channel_layouts=stereo,aresample=48000,asetrate=$([int](48000 * $rate)),aresample=48000,volume=$vol,adelay=$ms|$ms[s$n]"); $mix += "[s$n]"; $n++
        }
    } }
    $f.Add("anullsrc=r=48000:cl=stereo:d=$(Format-Num $total)[quiet]")
    $f.Add("[quiet]$($mix -join '')amix=inputs=$($mix.Count + 1):normalize=0:duration=first,alimiter=limit=0.89:level=0,afade=out:st=$(Format-Num ($total - 0.6)):d=0.6[a]")
    [IO.File]::WriteAllText("$dir\filter.txt", ($f -join ";`n"))
    $target = "$out\$($v.File)"
    $enc = @('-c:v', 'libx264', '-preset', 'slow') + $v.Video + @('-c:a', 'aac', '-b:a', '256k', '-ar', '48000', '-movflags', '+faststart')
    Invoke-Tool ffmpeg -v error -y @in '-/filter_complex' "$dir\filter.txt" -map '[v]' -map '[a]' -t (Format-Num $total) @enc $target
    "made $target ($(Format-Num $total) s, $($mix.Count) sounds)"
}

foreach ($v in $videos) {
    if (-not $SkipRecord) { Save-Scenes $v }
    Save-Video $v
}
