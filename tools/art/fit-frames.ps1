# Fits a clip's frames to another clip's geometry, for cutting them together with cut-avatar.ps1:
#
#   fit-frames.ps1 -Ref art\avatars\anim\mage\cast1\frame_00.png -In art\avatars\anim\mage_mjidle -Out art\avatars\anim\mage\idle
#
# Midjourney's idle loops are 544x720, but some casts were remade with Google Flow at another size (the
# player avatars: 720x1280; bot_02: padded to 544x844). The idle loop starts on the same still as the
# cast, so its first frame is the cast's first frame scaled and shifted: this finds that scale and
# shift (best match of the two, on a small grey copy: scales -MinScale..-MaxScale, shifts within the
# reference) and writes every frame_*.png of -In scaled and shifted onto a canvas the reference's size,
# filled with the colour of the reference's top-left pixel (its plain background).
param([string]$Ref, [string]$In, [string]$Out, [double]$MinScale = 0.9, [double]$MaxScale = 1.5)

Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @"
using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.IO;
using System.Linq;

public static class FitFrames {
    const int K = 4;   // the match runs on copies this many times smaller

    static float[] Grey(Bitmap b, int w, int h) {
        using (var s = new Bitmap(w, h, PixelFormat.Format32bppArgb)) {
            using (var g = Graphics.FromImage(s)) { g.InterpolationMode = InterpolationMode.HighQualityBilinear; g.DrawImage(b, 0, 0, w, h); }
            var r = new float[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { var c = s.GetPixel(x, y); r[y * w + x] = (c.R + c.G + c.B) / 3f; }
            return r;
        }
    }

    // Mean difference of the scaled source (sw x sh at dx, dy) and the reference, over the source's area.
    static double Diff(float[] refG, int rw, int rh, float[] src, int sw, int sh, int dx, int dy) {
        double sum = 0; int n = 0;
        for (int y = 0; y < sh; y++) {
            int ry = y + dy; if (ry < 0 || ry >= rh) continue;
            for (int x = 0; x < sw; x++) {
                int rx = x + dx; if (rx < 0 || rx >= rw) continue;
                sum += Math.Abs(refG[ry * rw + rx] - src[y * sw + x]); n++;
            }
        }
        return n < sw * sh / 2 ? double.MaxValue : sum / n;
    }

    public static string Run(string refPath, string inDir, string outDir, double minScale, double maxScale) {
        string[] files = Directory.GetFiles(inDir, "frame_*.png").OrderBy(f => f).ToArray();
        using (var rb = new Bitmap(refPath))
        using (var f0 = new Bitmap(files[0])) {
            int RW = rb.Width, RH = rb.Height, rw = RW / K, rh = RH / K;
            float[] refG = Grey(rb, rw, rh);
            double best = double.MaxValue, bs = 1; int bx = 0, by = 0;
            for (double s = minScale; s <= maxScale + 1e-9; s += 0.01) {
                int sw = (int)Math.Round(f0.Width * s / K), sh = (int)Math.Round(f0.Height * s / K);
                float[] src = Grey(f0, sw, sh);
                for (int dy = Math.Min(0, rh - sh); dy <= Math.Max(0, rh - sh); dy++)
                    for (int dx = Math.Min(0, rw - sw); dx <= Math.Max(0, rw - sw); dx++) {
                        double d = Diff(refG, rw, rh, src, sw, sh, dx, dy);
                        if (d < best) { best = d; bs = s; bx = dx; by = dy; }
                    }
            }
            // Refine at full size around the coarse match: scale +-0.01, shift +-K.
            double best2 = double.MaxValue, fs = bs; int fx = bx * K, fy = by * K;
            float[] refFull = Grey(rb, RW / 2, RH / 2);
            for (double s = bs - 0.01; s <= bs + 0.01 + 1e-9; s += 0.0025) {
                int sw = (int)Math.Round(f0.Width * s / 2), sh = (int)Math.Round(f0.Height * s / 2);
                float[] src = Grey(f0, sw, sh);
                for (int dy = by * K / 2 - K; dy <= by * K / 2 + K; dy++)
                    for (int dx = bx * K / 2 - K; dx <= bx * K / 2 + K; dx++) {
                        double d = Diff(refFull, RW / 2, RH / 2, src, sw, sh, dx, dy);
                        if (d < best2) { best2 = d; fs = s; fx = dx * 2; fy = dy * 2; }
                    }
            }
            Color bg = rb.GetPixel(0, 0);
            Directory.CreateDirectory(outDir);
            foreach (string f in files)
                using (var b = new Bitmap(f))
                using (var o = new Bitmap(RW, RH, PixelFormat.Format32bppArgb)) {
                    using (var g = Graphics.FromImage(o)) {
                        g.Clear(bg);
                        g.InterpolationMode = InterpolationMode.HighQualityBicubic;
                        g.PixelOffsetMode = PixelOffsetMode.HighQuality;
                        g.DrawImage(b, new RectangleF(fx, fy, (float)(b.Width * fs), (float)(b.Height * fs)));
                    }
                    o.Save(Path.Combine(outDir, Path.GetFileName(f)), ImageFormat.Png);
                }
            return String.Format("{0} frames: scale {1:0.0000}, at ({2}, {3}) on {4}x{5}, mean difference {6:0.0}", files.Length, fs, fx, fy, RW, RH, best2);
        }
    }
}
"@

$root = Join-Path $PSScriptRoot '..\..'
function Full($p) { if ([IO.Path]::IsPathRooted($p)) { $p } else { Join-Path $root $p } }
[FitFrames]::Run((Resolve-Path (Full $Ref)).Path, (Resolve-Path (Full $In)).Path, [IO.Path]::GetFullPath((Full $Out)), $MinScale, $MaxScale)
