# Makes the Google Ads pictures in art/ads/ (texts and status: art/ads/TEXTS.md): three ideas, each wide,
# square and tall, drawn by ad-pictures.html in headless Chrome from the game's own art and the raw store
# screenshots (art/store/screenshots/raw/), and saved as JPG.
#
#   make-ad-pictures.ps1                     all nine
#   make-ad-pictures.ps1 -Ideas mages        one idea
param([string[]]$Ideas = @('mages', 'rayo', 'muro'), [string]$Out = '',
      [string]$Chrome = 'C:\Program Files\Google\Chrome\Application\chrome.exe')
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
if (-not $Out) { $Out = "$root\art\ads" }
New-Item -ItemType Directory -Force $Out | Out-Null
$page = ([Uri](Join-Path $PSScriptRoot 'ad-pictures.html')).AbsoluteUri
$work = Join-Path $env:TEMP "ad-pictures-$PID"
$sizes = @(@('ancha', 1200, 628), @('cuadrada', 1200, 1200), @('vertical', 1200, 1500))
$jpeg = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { $_.MimeType -eq 'image/jpeg' }
$quality = New-Object System.Drawing.Imaging.EncoderParameters 1
$quality.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter ([System.Drawing.Imaging.Encoder]::Quality), 94L
New-Item -ItemType Directory -Force $work | Out-Null
try {
    foreach ($idea in $Ideas) {
        # The three sizes of an idea at the same time, each with a Chrome profile of its own.
        $runs = foreach ($s in $sizes) {
            $name = "$idea-$($s[0])"
            Start-Process $Chrome -PassThru -WindowStyle Hidden -ArgumentList @('--headless=new', '--disable-gpu', '--hide-scrollbars',
                '--allow-file-access-from-files', '--force-device-scale-factor=1', '--virtual-time-budget=30000',
                "--user-data-dir=`"$work\$name`"", "--window-size=$($s[1]),$($s[2])", "--screenshot=`"$work\$name.png`"",
                "`"${page}?k=$idea&w=$($s[1])&h=$($s[2])`"")
        }
        $runs | Wait-Process -Timeout 60
        foreach ($s in $sizes) {
            $name = "$idea-$($s[0])"
            $png = [System.Drawing.Bitmap]::FromFile("$work\$name.png")
            if ($png.Width -ne $s[1] -or $png.Height -ne $s[2]) { throw "$name came out as $($png.Width)x$($png.Height)" }
            $png.Save("$Out\$name.jpg", $jpeg, $quality); $png.Dispose()
            "made $Out\$name.jpg"
        }
    }
} finally { Remove-Item -Recurse -Force $work -ErrorAction SilentlyContinue }
