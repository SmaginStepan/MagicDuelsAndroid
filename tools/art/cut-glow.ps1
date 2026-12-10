# Cuts an effect clip on a black background into a sheet with alpha, leaving no dark shadow around it
# (the fatality effects, art/enemies/FATALITIES.md):
#
#   cut-glow.ps1 -Name fx_flames                 art/fatalities/anim/fx_flames/cast1/frame_*.png -> fx_flames.webp
#   cut-glow.ps1 -Name fx_rocks -Solid -Hi 60     a solid thing (rocks, the sheep): see -Solid
#
# Glow (the default, flames, lightning, water): black is fully transparent and every pixel is "un-screened"
# from black: alpha = how bright it is (its brightest channel, from -Lo to -Hi), colour divided by alpha. Drawn
# normally the result looks like the clip added onto whatever is behind it, without its black or any dark fringe.
# -Solid: only the dark background connected to the frame's edges (darker than -Hi) is removed, fading in from
# -Lo to -Hi; everything else stays opaque, so dark parts inside a solid shape (a rock's shadow side, the
# sheep's black face) don't turn see-through.
# The sheet is 8 frames across and 5 down (40 frames), each frame -Height pixels tall, the whole video frame.
# -FadeSides 0.15 fades the clip out over 15% of the frame's width at its left and right sides, so an effect that
# runs off the video's sides (the flowers, the water's pool) ends softly instead of in a straight line.
# -AltHi 140 -AltFrom 18 -AltTo 24 uses another -Hi for those frames (the sheep: its pink smoke, darker as it fades, goes
# see-through there, while the sheep's dark legs stay solid in the other frames).
# -Image cuts one picture instead of a clip, scaled to -Height and saved as <Name>.webp (a fatality's shop card):
#   cut-glow.ps1 -Name fatality_thunder -Image art/fatalities/originals/thunder.png
param([string]$Name, [string]$Art = 'art\fatalities', [int]$Lo = 8, [int]$Hi = 255, [switch]$Solid, [int]$Height = 300, [int]$Cols = 8, [double]$FadeSides = 0, [int]$AltHi = 0, [int]$AltFrom = -1, [int]$AltTo = -1, [string]$Image)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @"
using System; using System.Drawing; using System.Drawing.Imaging; using System.Collections.Generic; using System.Runtime.InteropServices;
public static class GlowCut {
  public static Bitmap Cut(Bitmap src, int lo, int hi, bool solid, double fadeSides) {
    int W = src.Width, H = src.Height;
    Bitmap b = new Bitmap(W, H, PixelFormat.Format32bppArgb);
    using (Graphics g = Graphics.FromImage(b)) g.DrawImage(src, 0, 0, W, H);
    var d = b.LockBits(new Rectangle(0, 0, W, H), ImageLockMode.ReadWrite, PixelFormat.Format32bppArgb);
    byte[] px = new byte[W * H * 4]; Marshal.Copy(d.Scan0, px, 0, px.Length);
    bool[] bg = null;
    if (solid) {
      // The background: dark pixels reachable from the frame's edges through dark pixels.
      bg = new bool[W * H]; var q = new Queue<int>();
      for (int x = 0; x < W; x++) { q.Enqueue(x); q.Enqueue((H - 1) * W + x); }
      for (int y = 0; y < H; y++) { q.Enqueue(y * W); q.Enqueue(y * W + W - 1); }
      while (q.Count > 0) {
        int i = q.Dequeue(); if (bg[i]) continue; int o = i * 4;
        int m = Math.Max(px[o], Math.Max(px[o + 1], px[o + 2])); if (m >= hi) continue;
        bg[i] = true; int x = i % W, y = i / W;
        if (x > 0) q.Enqueue(i - 1); if (x < W - 1) q.Enqueue(i + 1); if (y > 0) q.Enqueue(i - W); if (y < H - 1) q.Enqueue(i + W);
      }
    }
    for (int i = 0; i < W * H; i++) {
      int o = i * 4;
      if (solid && !bg[i]) { px[o + 3] = 255; continue; }
      int m = Math.Max(px[o], Math.Max(px[o + 1], px[o + 2]));
      double a = (m - lo) / (double)(hi - lo); if (a < 0) a = 0; if (a > 1) a = 1;
      if (a <= 0) { px[o] = px[o + 1] = px[o + 2] = px[o + 3] = 0; continue; }
      // Un-blend from black: the colour this pixel would have at full strength (for a solid shape's soft edge,
      // its colour over the background's black divided out, so the edge doesn't darken what is behind it).
      double k = solid ? 1.0 / a : 255.0 / Math.Max(1, m);
      for (int c = 0; c < 3; c++) { double v = px[o + c] * k; px[o + c] = (byte)(v > 255 ? 255 : v); }
      px[o + 3] = (byte)(255 * a);
    }
    if (fadeSides > 0) {
      double fw = W * fadeSides;
      for (int i = 0; i < W * H; i++) {
        int x = i % W; double e = Math.Min(x, W - 1 - x) / fw; if (e >= 1) continue;
        e = e * e * (3 - 2 * e);
        px[i * 4 + 3] = (byte)(px[i * 4 + 3] * e);
      }
    }
    Marshal.Copy(px, 0, d.Scan0, px.Length); b.UnlockBits(d);
    return b;
  }
}
"@
$root = Join-Path $PSScriptRoot '..\..'
$res = (Resolve-Path (Join-Path $root 'app\src\main\res\drawable-nodpi')).Path
if ($Image) {
    $src = New-Object System.Drawing.Bitmap (Resolve-Path $Image).Path
    $cut = [GlowCut]::Cut($src, $Lo, $Hi, $Solid.IsPresent, $FadeSides); $src.Dispose()
    $w = [int][math]::Round($Height * $cut.Width / $cut.Height)
    $pic = New-Object System.Drawing.Bitmap $w, $Height, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($pic); $g.CompositingMode = 'SourceCopy'; $g.InterpolationMode = 'HighQualityBicubic'
    $g.DrawImage($cut, 0, 0, $w, $Height); $g.Dispose(); $cut.Dispose()
    $png = Join-Path $res "$Name.png"
    Remove-Item (Join-Path $res "$Name.webp") -ErrorAction SilentlyContinue
    $pic.Save($png, [System.Drawing.Imaging.ImageFormat]::Png); $pic.Dispose()
    & (Join-Path $PSScriptRoot 'to-webp.ps1') -Files $png
    "{0}: {1}x{2}" -f $Name, $w, $Height
    return
}
$dir = (Resolve-Path (Join-Path $root "$Art\anim\$Name\cast1")).Path
$files = @(Get-ChildItem $dir -Filter 'frame_*.png' | Sort-Object Name)
$first = [System.Drawing.Image]::FromFile($files[0].FullName); $fw = [int][math]::Round($Height * $first.Width / $first.Height); $first.Dispose()
$rows = [int][math]::Ceiling($files.Count / $Cols)
$sheet = New-Object System.Drawing.Bitmap ($Cols * $fw), ($rows * $Height), ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($sheet); $g.CompositingMode = 'SourceCopy'; $g.InterpolationMode = 'HighQualityBicubic'
for ($k = 0; $k -lt $files.Count; $k++) {
    $src = New-Object System.Drawing.Bitmap $files[$k].FullName
    $hiK = if ($AltHi -gt 0 -and $k -ge $AltFrom -and $k -le $AltTo) { $AltHi } else { $Hi }
    $cut = [GlowCut]::Cut($src, $Lo, $hiK, $Solid.IsPresent, $FadeSides); $src.Dispose()
    $g.DrawImage($cut, ($k % $Cols) * $fw, [math]::Floor($k / $Cols) * $Height, $fw, $Height); $cut.Dispose()
}
$g.Dispose()
$png = Join-Path $res "$Name.png"
Remove-Item (Join-Path $res "$Name.webp") -ErrorAction SilentlyContinue
$sheet.Save($png, [System.Drawing.Imaging.ImageFormat]::Png); $sheet.Dispose()
& (Join-Path $PSScriptRoot 'to-webp.ps1') -Files $png
"{0}: {1} frames, frame {2}x{3}" -f $Name, $files.Count, $fw, $Height
