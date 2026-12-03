# Blacks out the faint background glow a Midjourney ending reveals once the figure has gone (the figure hid it
# in the first frame), so cut-avatar's flood fill removes it instead of leaving it as an opaque dark blob
# (bot_10's dust, explode and burrow). The clip's last frame, where the figure has gone, is the plate: in every
# frame, a pixel where the plate is dim (brightest channel up to -Hi) and that is within -Tol of the plate moves
# to the frame's background colour (its darkest corner) by t = 1 - difference / Tol, so the figure, smoke and
# anything brighter than the glow stay.
# A figure's dark parts inside its light outline stay too: cut-avatar only removes black reached from the border.
# For a clip whose figure stays (happy: light from a raised torch brightens the background into dark boxes),
# take the first frame as the plate with -Outside: only the plate's background, reached from its top and side
# edges through dim pixels, is blacked out, so the dark inside of the figure keeps its colour.
# -Chroma 12 leaves a plate pixel alone when it is coloured (its channels spread 12 or more): the glow is grey,
# while what the figure leaves in the last frame (a robe heap, mud) is coloured and must stay.
#   .\tools\art\deplate-black.ps1 -Dir art\enemies\anim\bot_10\fatal_dust -Hi 80 -Tol 30 -Chroma 12
#   .\tools\art\deplate-black.ps1 -Dir art\enemies\anim\bot_17\fatal_happy -Hi 80 -Tol 30 -Plate frame_00.png -Outside
# Rewrites the frames in place (the plate frame too).
param([Parameter(Mandatory)][string]$Dir, [int]$Hi = 60, [int]$Tol = 16, [string]$Plate = '', [switch]$Outside, [int]$Chroma = 256)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
if (-not ('Deplate' -as [type])) { Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System; using System.Drawing; using System.Drawing.Imaging; using System.Runtime.InteropServices;
public static class Deplate {
  public static byte[] Pixels(Bitmap src, out int stride) {
    var b = new Bitmap(src.Width, src.Height, PixelFormat.Format32bppArgb);
    using (var g = Graphics.FromImage(b)) g.DrawImage(src, 0, 0, src.Width, src.Height);
    var d = b.LockBits(new Rectangle(0, 0, b.Width, b.Height), ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
    var px = new byte[d.Stride * b.Height]; Marshal.Copy(d.Scan0, px, 0, px.Length); stride = d.Stride; b.UnlockBits(d); b.Dispose();
    return px;
  }
  // -Outside: the plate's dim pixels reached from its top, left and right edges through dim pixels (its
  // background, not the dark inside of a figure that stays put), the only ones the plate may black out.
  public static bool[] Outside(byte[] plate, int w, int h, int hi) {
    var m = new bool[w * h]; var q = new System.Collections.Generic.Queue<int>();
    Func<int, bool> dim = k => Math.Max(plate[k * 4 + 2], Math.Max(plate[k * 4 + 1], plate[k * 4])) <= hi;
    for (int x = 0; x < w; x++) if (dim(x)) { m[x] = true; q.Enqueue(x); }
    for (int y = 0; y < h; y++) foreach (int x in new[] { 0, w - 1 }) { int k = y * w + x; if (!m[k] && dim(k)) { m[k] = true; q.Enqueue(k); } }
    while (q.Count > 0) { int k = q.Dequeue(), x = k % w, y = k / w;
      foreach (int n in new[] { x > 0 ? k - 1 : -1, x < w - 1 ? k + 1 : -1, y > 0 ? k - w : -1, y < h - 1 ? k + w : -1 })
        if (n >= 0 && !m[n] && dim(n)) { m[n] = true; q.Enqueue(n); } }
    return m;
  }
  public static Bitmap Run(Bitmap src, byte[] plate, int hi, int tol, bool[] mask, int chroma) {
    int stride; var px = Pixels(src, out stride);
    // The target: the frame's own background, its darkest corner (2 px in), so a dark grey or olive one
    // (-FrameBg opponents) stays one colour with the pockets the plate can't reach.
    int w = src.Width, h = src.Height, best = -1, bestSum = int.MaxValue;
    foreach (int c in new[] { (2 * w + 2) * 4, (2 * w + w - 3) * 4, ((h - 3) * w + 2) * 4, ((h - 3) * w + w - 3) * 4 }) {
      int s = px[c] + px[c + 1] + px[c + 2]; if (s < bestSum) { bestSum = s; best = c; } }
    int tb = px[best], tg = px[best + 1], tr = px[best + 2];
    for (int i = 0; i < px.Length && i < plate.Length; i += 4) {
      if (mask != null && !mask[i / 4]) continue;
      int pb = plate[i], pg = plate[i + 1], pr = plate[i + 2];
      if (Math.Max(pr, Math.Max(pg, pb)) > hi) continue;
      if (Math.Max(pr, Math.Max(pg, pb)) - Math.Min(pr, Math.Min(pg, pb)) >= chroma) continue;   // coloured: remains, not glow
      int diff = Math.Max(Math.Abs(px[i] - pb), Math.Max(Math.Abs(px[i + 1] - pg), Math.Abs(px[i + 2] - pr)));
      if (diff >= tol) continue;
      double k = (double)diff / tol;   // 0 at the plate (the background colour), 1 at the edge of the tolerance (unchanged)
      px[i] = (byte)(tb + (px[i] - tb) * k); px[i + 1] = (byte)(tg + (px[i + 1] - tg) * k); px[i + 2] = (byte)(tr + (px[i + 2] - tr) * k);
    }
    var b = new Bitmap(src.Width, src.Height, PixelFormat.Format32bppArgb);
    var d = b.LockBits(new Rectangle(0, 0, b.Width, b.Height), ImageLockMode.WriteOnly, PixelFormat.Format32bppArgb);
    Marshal.Copy(px, 0, d.Scan0, px.Length); b.UnlockBits(d); return b;
  }
}
'@ }
$frames = @(Get-ChildItem $Dir -Filter frame_*.png | Sort-Object Name)
$pf = if ($Plate) { Join-Path $Dir $Plate } else { $frames[-1].FullName }
$pb = [System.Drawing.Bitmap]::FromFile($pf); $stride = 0; $platepx = [Deplate]::Pixels($pb, [ref]$stride)
$mask = if ($Outside) { [Deplate]::Outside($platepx, $pb.Width, $pb.Height, $Hi) } else { $null }; $pb.Dispose()
foreach ($f in $frames) {
  $src = [System.Drawing.Bitmap]::FromFile($f.FullName); $out = [Deplate]::Run($src, $platepx, $Hi, $Tol, $mask, $Chroma); $src.Dispose()
  $out.Save($f.FullName, [System.Drawing.Imaging.ImageFormat]::Png); $out.Dispose() }
"deplated $($frames.Count) frames in $Dir (plate $(Split-Path $pf -Leaf))"
