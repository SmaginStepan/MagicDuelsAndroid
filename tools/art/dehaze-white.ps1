# Fades the soft grey haze Midjourney leaves on a white background into that background, so cut-avatar's
# flood fill removes it instead of cutting it out as an opaque pale disc (bot_01's fatality clips: the haze
# shows up as the figure crumbles or sinks). A pixel counts as haze when it is cool or neutral (green and blue
# no lower than red, minus a little) and light; it moves towards the frame's background colour (its top-left
# corner) by t = clamp((brightness - Lo) / (Hi - Lo)), so dark parts of the figure and warm colours stay.
#   .\tools\art\dehaze-white.ps1 -Dir art\enemies\anim\bot_01\fatal_dust [-Lo 100] [-Hi 130]
# Rewrites the frames in place.
param([Parameter(Mandatory)][string]$Dir, [double]$Lo = 100, [double]$Hi = 130)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System; using System.Drawing; using System.Drawing.Imaging; using System.Runtime.InteropServices;
public static class Dehaze {
  public static Bitmap Run(Bitmap src, double lo, double hi) {
    var b = new Bitmap(src.Width, src.Height, PixelFormat.Format32bppArgb);
    using (var g = Graphics.FromImage(b)) g.DrawImage(src, 0, 0, src.Width, src.Height);
    var d = b.LockBits(new Rectangle(0, 0, b.Width, b.Height), ImageLockMode.ReadWrite, PixelFormat.Format32bppArgb);
    var px = new byte[d.Stride * b.Height]; Marshal.Copy(d.Scan0, px, 0, px.Length);
    double bb = px[0], bg = px[1], br = px[2];
    for (int i = 0; i < px.Length; i += 4) {
      double B = px[i], G = px[i + 1], R = px[i + 2];
      if (G < R - 3 || B < R - 6 || Math.Max(R, Math.Max(G, B)) - Math.Min(R, Math.Min(G, B)) > 30) continue;
      double t = ((R + G + B) / 3 - lo) / (hi - lo); if (t <= 0) continue; if (t > 1) t = 1;
      px[i] = (byte)(B + (bb - B) * t); px[i + 1] = (byte)(G + (bg - G) * t); px[i + 2] = (byte)(R + (br - R) * t);
    }
    Marshal.Copy(px, 0, d.Scan0, px.Length); b.UnlockBits(d); return b;
  }
}
'@
$n = 0
foreach ($f in Get-ChildItem $Dir -Filter frame_*.png) {
  $src = [System.Drawing.Bitmap]::FromFile($f.FullName); $out = [Dehaze]::Run($src, $Lo, $Hi); $src.Dispose()
  $out.Save($f.FullName, [System.Drawing.Imaging.ImageFormat]::Png); $out.Dispose(); $n++ }
"dehazed $n frames in $Dir"
