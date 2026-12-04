param([string]$Sheet, [int]$From, [int]$To = 39, [string]$Rect, [int]$Max = 80, [int]$Cols = 8, [int]$FrameH = 300, [int]$MaxAlpha = 0)
# Makes dark pixels (every channel under $Max) transparent inside $Rect ("x,y,w,h" in frame pixels) of frames From..To
# of the app's res\<Sheet>.webp: for a dark background blob the cut leaves where the figure was. Bright shards stay.
# -MaxAlpha N also clears every faint pixel (alpha under N) there, whatever its colour: for a faint glow ring.
# Re-encodes with to-webp -Quality 75 -AlphaQ 85 like cut-avatar.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$root = Split-Path (Split-Path $PSScriptRoot); . "$PSScriptRoot\sheet-dir.ps1"; $res = Get-SheetDir $root $Sheet
$t = "$env:TEMP\cleardark_$Sheet.png"
& "$root\tools\art\bin\dwebp.exe" -quiet "$res\$Sheet.webp" -o $t
$src = [System.Drawing.Bitmap]::FromFile($t)
$b = New-Object System.Drawing.Bitmap $src.Width, $src.Height, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($b); $g.CompositingMode = 'SourceCopy'; $g.DrawImage($src, 0, 0, $src.Width, $src.Height); $g.Dispose(); $src.Dispose()
$fw = [int]($b.Width / $Cols); $rx, $ry, $rw, $rh = $Rect -split ',' | ForEach-Object { [int]$_ }
$data = $b.LockBits((New-Object System.Drawing.Rectangle 0, 0, $b.Width, $b.Height), 'ReadWrite', ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb))
$stride = $data.Stride; $buf = New-Object byte[] ($stride * $b.Height)
[System.Runtime.InteropServices.Marshal]::Copy($data.Scan0, $buf, 0, $buf.Length)
$n = 0
for ($i = $From; $i -le $To; $i++) {
  $ox = ($i % $Cols) * $fw; $oy = [math]::Floor($i / $Cols) * $FrameH
  for ($y = $ry; $y -lt [math]::Min($ry + $rh, $FrameH); $y++) { $row = ($oy + $y) * $stride
    for ($x = $rx; $x -lt [math]::Min($rx + $rw, $fw); $x++) { $p = $row + ($ox + $x) * 4
      if ($buf[$p + 3] -gt 0 -and (($buf[$p] -lt $Max -and $buf[$p + 1] -lt $Max -and $buf[$p + 2] -lt $Max) -or $buf[$p + 3] -lt $MaxAlpha)) { $buf[$p + 3] = 0; $n++ } } } }
[System.Runtime.InteropServices.Marshal]::Copy($buf, 0, $data.Scan0, $buf.Length); $b.UnlockBits($data)
$b.Save("$res\$Sheet.png", [System.Drawing.Imaging.ImageFormat]::Png); $b.Dispose(); Remove-Item $t
& "$root\tools\art\to-webp.ps1" -Files "$res\$Sheet.png" -Quality 75 -AlphaQ 85 | Out-Null
"$Sheet`: cleared $n dark$(if ($MaxAlpha) { ' or faint' }) pixels in $Rect of frames $From-$To"
