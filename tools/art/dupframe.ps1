param([string]$Sheet, [int]$Dst, [int]$Src, [int]$Cols = 8, [int]$FrameH = 300)
# Replaces frame $Dst of the app's res\<Sheet>.webp with a copy of frame $Src (a one-frame cut fault), re-encoding like cut-avatar.
$ErrorActionPreference = 'Stop'; Add-Type -AssemblyName System.Drawing
$root = Split-Path (Split-Path $PSScriptRoot); . "$PSScriptRoot\sheet-dir.ps1"; $res = Get-SheetDir $root $Sheet; $t = "$env:TEMP\dup_$Sheet.png"
& "$root\tools\art\bin\dwebp.exe" -quiet "$res\$Sheet.webp" -o $t
$a = [System.Drawing.Bitmap]::FromFile($t); $W = $a.Width; $H = $a.Height; $fw = [int]($W / $Cols)
$o = New-Object System.Drawing.Bitmap $W, $H, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb); $g = [System.Drawing.Graphics]::FromImage($o); $g.CompositingMode = 'SourceCopy'
$g.DrawImage($a, 0, 0, $W, $H)
$rs = New-Object System.Drawing.Rectangle (($Src % $Cols) * $fw), ([math]::Floor($Src / $Cols) * $FrameH), $fw, $FrameH
$rd = New-Object System.Drawing.Rectangle (($Dst % $Cols) * $fw), ([math]::Floor($Dst / $Cols) * $FrameH), $fw, $FrameH
$g.DrawImage($a, $rd, $rs, [System.Drawing.GraphicsUnit]::Pixel); $g.Dispose(); $a.Dispose()
$o.Save("$res\$Sheet.png", [System.Drawing.Imaging.ImageFormat]::Png); $o.Dispose(); Remove-Item $t
& "$root\tools\art\to-webp.ps1" -Files "$res\$Sheet.png" -Quality 75 -AlphaQ 85 | Out-Null
"$Sheet`: frame $Dst replaced by a copy of frame $Src"
