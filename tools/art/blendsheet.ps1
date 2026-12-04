param([string]$Sheet, [string]$First, [int]$From, [int]$To, [int]$Cols = 8, [int]$FrameH = 300)
# Crossfades two cuts of one clip: frames before From come from the webp sheet $First (an earlier cut saved aside), frames
# after To from the app's current res\<Sheet>.webp, and frames From..To blend from one to the other (RGBA lerp).
# For a background patch that one cut keeps and the other removes, so it fades out instead of vanishing between two frames.
# Re-encodes with to-webp -Quality 75 -AlphaQ 85 like cut-avatar. Both sheets must have the same size.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$root = Split-Path (Split-Path $PSScriptRoot); . "$PSScriptRoot\sheet-dir.ps1"; $res = Get-SheetDir $root $Sheet
$ta = "$env:TEMP\blend_a_$Sheet.png"; $tb = "$env:TEMP\blend_b_$Sheet.png"
& "$root\tools\art\bin\dwebp.exe" -quiet $First -o $ta; & "$root\tools\art\bin\dwebp.exe" -quiet "$res\$Sheet.webp" -o $tb
function Read-Argb($path) { $s = [System.Drawing.Bitmap]::FromFile($path)
  $b = New-Object System.Drawing.Bitmap $s.Width, $s.Height, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
  $g = [System.Drawing.Graphics]::FromImage($b); $g.CompositingMode = 'SourceCopy'; $g.DrawImage($s, 0, 0, $s.Width, $s.Height); $g.Dispose(); $s.Dispose(); $b }
$a = Read-Argb $ta; $b = Read-Argb $tb
if ($a.Width -ne $b.Width -or $a.Height -ne $b.Height) { throw "sizes differ" }
$rect = New-Object System.Drawing.Rectangle 0, 0, $b.Width, $b.Height; $pf = [System.Drawing.Imaging.PixelFormat]::Format32bppArgb
$da = $a.LockBits($rect, 'ReadOnly', $pf); $db = $b.LockBits($rect, 'ReadWrite', $pf); $stride = $db.Stride
$ba = New-Object byte[] ($stride * $b.Height); $bb = New-Object byte[] ($stride * $b.Height)
[System.Runtime.InteropServices.Marshal]::Copy($da.Scan0, $ba, 0, $ba.Length); [System.Runtime.InteropServices.Marshal]::Copy($db.Scan0, $bb, 0, $bb.Length)
$fw = [int]($b.Width / $Cols); $n = [int]($b.Height / $FrameH) * $Cols
for ($i = 0; $i -lt [math]::Min($To + 1, $n); $i++) {
  $t = if ($i -lt $From) { 0.0 } else { ($i - $From + 1) / ($To - $From + 2) }   # weight of the current cut
  $ox = ($i % $Cols) * $fw; $oy = [math]::Floor($i / $Cols) * $FrameH
  for ($y = 0; $y -lt $FrameH; $y++) { $row = ($oy + $y) * $stride + $ox * 4
    for ($k = 0; $k -lt $fw * 4; $k++) { $p = $row + $k; $bb[$p] = [byte][math]::Round($ba[$p] * (1 - $t) + $bb[$p] * $t) } } }
[System.Runtime.InteropServices.Marshal]::Copy($bb, 0, $db.Scan0, $bb.Length); $a.UnlockBits($da); $b.UnlockBits($db); $a.Dispose()
$b.Save("$res\$Sheet.png", [System.Drawing.Imaging.ImageFormat]::Png); $b.Dispose(); Remove-Item $ta, $tb
& "$root\tools\art\to-webp.ps1" -Files "$res\$Sheet.png" -Quality 75 -AlphaQ 85 | Out-Null
"$Sheet`: frames 0-$($From - 1) from $(Split-Path $First -Leaf), $From-$To blended, the rest from the current cut"
