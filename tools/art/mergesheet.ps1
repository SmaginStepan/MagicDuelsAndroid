param([string]$Sheet, [string]$First, [int]$From, [int]$To = 999, [int]$Cols = 8, [int]$FrameH = 300)
# Splices two cuts of one clip: frames outside From..To come from the webp sheet $First (an earlier cut saved aside), frames From..To
# from the app's current res\<Sheet>.webp (the later cut). Re-encodes with to-webp -Quality 75 -AlphaQ 85 like cut-avatar.
# Both sheets must have the same size (same crop).
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$root = Split-Path (Split-Path $PSScriptRoot); . "$PSScriptRoot\sheet-dir.ps1"; $res = Get-SheetDir $root $Sheet
$ta = "$env:TEMP\merge_a_$Sheet.png"; $tb = "$env:TEMP\merge_b_$Sheet.png"
& "$root\tools\art\bin\dwebp.exe" -quiet $First -o $ta; & "$root\tools\art\bin\dwebp.exe" -quiet "$res\$Sheet.webp" -o $tb
$a = [System.Drawing.Bitmap]::FromFile($ta); $b = [System.Drawing.Bitmap]::FromFile($tb)
if ($a.Width -ne $b.Width -or $a.Height -ne $b.Height) { throw "sizes differ: $($a.Width)x$($a.Height) vs $($b.Width)x$($b.Height)" }
$W = $b.Width; $H = $b.Height; $fw = [int]($W / $Cols)
$o = New-Object System.Drawing.Bitmap $W, $H, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($o); $g.CompositingMode = 'SourceCopy'
$g.DrawImage($b, 0, 0, $W, $H)
$n = [int]($H / $FrameH) * $Cols; for ($i = 0; $i -lt $n; $i++) { if ($i -ge $From -and $i -le $To) { continue }; $r =New-Object System.Drawing.Rectangle (($i % $Cols) * $fw), ([math]::Floor($i / $Cols) * $FrameH), $fw, $FrameH
  $g.DrawImage($a, $r, $r, [System.Drawing.GraphicsUnit]::Pixel) }
$g.Dispose(); $a.Dispose(); $b.Dispose()
$o.Save("$res\$Sheet.png", [System.Drawing.Imaging.ImageFormat]::Png); $o.Dispose(); Remove-Item $ta, $tb
& "$root\tools\art\to-webp.ps1" -Files "$res\$Sheet.png" -Quality 75 -AlphaQ 85 | Out-Null
"$Sheet`: frames $From-$([math]::Min($To, $n - 1)) from the current cut, the rest from $(Split-Path $First -Leaf)"
