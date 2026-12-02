# Cuts the league icons (solid metal shield crests on black, see art/leagues/PROMPTS.md) into
# transparent square sprites:
#
#   cut-leagues.ps1     art/leagues/originals/<league>.png -> art/leagues/sprites/<league>.png
#                       and res/drawable-nodpi/league_<league>.webp
#
# Unlike cut-symbols.ps1 (glowing art, alpha from brightness everywhere), a crest has dark metal inside
# it, so only the black background is keyed: the pixels no brighter than the league's flood level
# that are reachable from the image's edges. Their alpha comes from brightness (a ramp from just above
# the brightest border pixel, colour un-multiplied, so the soft glow around the crest stays);
# everything enclosed by the crest stays opaque. The crop is a square around the clearly visible part,
# centred on it, with a small margin.
#
# Flood levels: Bronze's shaded right half is barely brighter than the background, so its flood stays
# low (30) or the key leaks into the shield; Gold and Platinum sit in a soft haze, so theirs is high (80)
# or the haze is kept as an opaque disc.
param([int]$Size = 512, [int]$Ramp = 50)
$floods = [ordered]@{ bronze = 30; silver = 40; gold = 80; platinum = 80; diamond = 40 }
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @"
using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.Runtime.InteropServices;

public static class CrestCutter {
    public static string Cut(string src, string dst, int size, int ramp, int flood) {
        using (Bitmap b = new Bitmap(src)) {
            int W = b.Width, H = b.Height;
            BitmapData d = b.LockBits(new Rectangle(0, 0, W, H), ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
            int s = d.Stride;
            byte[] px = new byte[s * H];
            Marshal.Copy(d.Scan0, px, 0, px.Length);
            b.UnlockBits(d);
            // The background: dark pixels connected to the image's edges.
            bool[] bg = new bool[W * H];
            Queue<int> q = new Queue<int>();
            Func<int, int> v = (int p) => { int i = (p / W) * s + (p % W) * 4; return Math.Max(px[i], Math.Max(px[i + 1], px[i + 2])); };
            // The alpha ramp starts just above the brightest border pixel, so the plain background is clear.
            int lo = 0;
            for (int x = 0; x < W; x++) lo = Math.Max(lo, Math.Max(v(x), v((H - 1) * W + x)));
            for (int y = 0; y < H; y++) lo = Math.Max(lo, Math.Max(v(y * W), v(y * W + W - 1)));
            lo += 3;
            int hi = lo + ramp;
            for (int x = 0; x < W; x++) { q.Enqueue(x); q.Enqueue((H - 1) * W + x); }
            for (int y = 0; y < H; y++) { q.Enqueue(y * W); q.Enqueue(y * W + W - 1); }
            while (q.Count > 0) {
                int p = q.Dequeue();
                if (bg[p] || v(p) > flood) continue;
                bg[p] = true;
                int x = p % W, y = p / W;
                if (x > 0) q.Enqueue(p - 1);
                if (x < W - 1) q.Enqueue(p + 1);
                if (y > 0) q.Enqueue(p - W);
                if (y < H - 1) q.Enqueue(p + W);
            }
            // Bright pixels right next to the background (the crest's glow) also take brightness alpha,
            // so the glow fades out instead of ending in a hard line.
            byte[] alpha = new byte[W * H];
            int x0 = W, y0 = H, x1 = 0, y1 = 0;
            for (int p = 0; p < W * H; p++) {
                int a;
                if (bg[p]) a = (int)Math.Round(255.0 * Math.Min(1.0, Math.Max(0.0, (v(p) - lo) / (double)(hi - lo))));
                else a = 255;
                alpha[p] = (byte)a;
                if (a > 80) {
                    int x = p % W, y = p / W;
                    if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y;
                }
            }
            using (Bitmap cut = new Bitmap(W, H, PixelFormat.Format32bppArgb)) {
                BitmapData cd = cut.LockBits(new Rectangle(0, 0, W, H), ImageLockMode.WriteOnly, PixelFormat.Format32bppArgb);
                byte[] cp = new byte[cd.Stride * H];
                for (int p = 0; p < W * H; p++) {
                    int i = (p / W) * s + (p % W) * 4, o = (p / W) * cd.Stride + (p % W) * 4;
                    int a = alpha[p];
                    double k = a > 0 ? 255.0 / a : 0;
                    // Un-multiply background pixels (drawn over black they give the original back).
                    for (int c = 0; c < 3; c++) cp[o + c] = bg[p] ? (byte)Math.Min(255, px[i + c] * k) : px[i + c];
                    cp[o + 3] = (byte)a;
                }
                Marshal.Copy(cp, 0, cd.Scan0, cp.Length);
                cut.UnlockBits(cd);
                int side = (int)(Math.Max(x1 - x0, y1 - y0) * 1.06);
                int cx = (x0 + x1) / 2, cy = (y0 + y1) / 2;
                using (Bitmap o = new Bitmap(size, size, PixelFormat.Format32bppArgb))
                using (Graphics g = Graphics.FromImage(o)) {
                    g.CompositingMode = CompositingMode.SourceCopy;
                    g.InterpolationMode = InterpolationMode.HighQualityBicubic;
                    g.PixelOffsetMode = PixelOffsetMode.HighQuality;
                    g.Clear(Color.Transparent);
                    g.DrawImage(cut, new Rectangle(0, 0, size, size), cx - side / 2, cy - side / 2, side, side, GraphicsUnit.Pixel);
                    o.Save(dst, ImageFormat.Png);
                }
                return String.Format("visible=({0},{1})-({2},{3}) side={4} ramp={5}..{6}", x0, y0, x1, y1, side, lo, hi);
            }
        }
    }
}
"@

$root = Resolve-Path (Join-Path $PSScriptRoot '..\..')
$originals = Join-Path $root 'art\leagues\originals'
$sprites = Join-Path $root 'art\leagues\sprites'
$res = Join-Path $root 'app\src\main\res\drawable-nodpi'
$cwebp = Join-Path $PSScriptRoot 'bin\cwebp.exe'
New-Item -ItemType Directory -Force $sprites | Out-Null
foreach ($league in $floods.Keys) {
    $src = Join-Path $originals "$league.png"
    $png = Join-Path $sprites "$league.png"
    $info = [CrestCutter]::Cut($src, $png, $Size, $Ramp, $floods[$league])
    $webp = Join-Path $res "league_$league.webp"
    & $cwebp -quiet -q 92 -alpha_q 100 -m 6 -sharp_yuv $png -o $webp
    if ($LASTEXITCODE -ne 0) { throw "cwebp failed on $png" }
    "{0}: {1}, {2:N0} KB" -f $league, $info, ((Get-Item $webp).Length / 1KB)
}
