param([string]$Sheet, [int]$MinArea = 800, [int]$DarkMax = 100, [int]$Cols = 8, [int]$FrameH = 300)
# Removes dark specks from a cut sheet (app res name without extension): in each frame, an opaque patch (alpha >= 16,
# 8-connected) smaller than -MinArea pixels whose mean brightness (brightest channel) is under -DarkMax goes fully
# transparent. Drifting dark smoke cut as loose dark blobs goes; the figure, and small bright parts (crystals,
# sparks), stay. Re-encodes with to-webp -Quality 75 -AlphaQ 85 like cut-avatar.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
if (-not ('Despeckle' -as [type])) { Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System; using System.Collections.Generic; using System.Drawing; using System.Drawing.Imaging; using System.Runtime.InteropServices;
public static class Despeckle {
  public static int Run(string inPng, string outPng, int cols, int fh, int minArea, int darkMax) {
    var src = new Bitmap(inPng); int W = src.Width, H = src.Height;
    var b = new Bitmap(W, H, PixelFormat.Format32bppArgb); using (var g = Graphics.FromImage(b)) g.DrawImage(src, 0, 0, W, H); src.Dispose();
    var d = b.LockBits(new Rectangle(0, 0, W, H), ImageLockMode.ReadWrite, PixelFormat.Format32bppArgb);
    var px = new byte[d.Stride * H]; Marshal.Copy(d.Scan0, px, 0, px.Length); int st = d.Stride;
    int fw = W / cols, rows = H / fh, removed = 0;
    var lab = new int[W * H];
    for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
      int x0 = c * fw, y0 = r * fh;
      var comps = new List<List<int>>();
      for (int y = y0; y < y0 + fh; y++) for (int x = x0; x < x0 + fw; x++) {
        int k = y * W + x; if (lab[k] != 0 || px[y * st + x * 4 + 3] < 16) continue;
        var list = new List<int>(); var q = new Queue<int>(); q.Enqueue(k); lab[k] = comps.Count + 1;
        while (q.Count > 0) { int p = q.Dequeue(); list.Add(p); int px_ = p % W, py = p / W;
          for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) { int nx = px_ + dx, ny = py + dy;
            if (nx < x0 || nx >= x0 + fw || ny < y0 || ny >= y0 + fh) continue; int n = ny * W + nx;
            if (lab[n] == 0 && px[ny * st + nx * 4 + 3] >= 16) { lab[n] = comps.Count + 1; q.Enqueue(n); } } }
        comps.Add(list); }
      foreach (var list in comps) { if (list.Count >= minArea) continue;
        double sum = 0; foreach (int p in list) { int o = (p / W) * st + (p % W) * 4; sum += Math.Max(px[o], Math.Max(px[o + 1], px[o + 2])); }
        if (sum / list.Count >= darkMax) continue;
        foreach (int p in list) { int o = (p / W) * st + (p % W) * 4; px[o] = px[o + 1] = px[o + 2] = px[o + 3] = 0; }
        removed++; } }
    Marshal.Copy(px, 0, d.Scan0, px.Length); b.UnlockBits(d); b.Save(outPng, ImageFormat.Png); b.Dispose();
    return removed;
  }
}
'@ }
$root = Split-Path (Split-Path $PSScriptRoot); . "$PSScriptRoot\sheet-dir.ps1"; $res = Get-SheetDir $root $Sheet
$tmp = "$env:TEMP\desp_$Sheet.png"; & "$root\tools\art\bin\dwebp.exe" -quiet "$res\$Sheet.webp" -o $tmp
$n = [Despeckle]::Run($tmp, "$res\$Sheet.png", $Cols, $FrameH, $MinArea, $DarkMax); Remove-Item $tmp
& "$root\tools\art\to-webp.ps1" -Files "$res\$Sheet.png" -Quality 75 -AlphaQ 85 | Out-Null
"$Sheet`: removed $n dark specks (under $MinArea px, mean under $DarkMax)"
