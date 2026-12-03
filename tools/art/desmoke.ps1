param([string]$Dir, [int]$Hi = 70, [int]$Chroma = 12)
# Drifting smoke on a dark background: every frame is its own plate for deplate-black -Outside, so the dim smoke
# (brightest channel up to -Hi, colour spread under -Chroma) reached from the top and side edges through dim
# pixels goes to the background colour, and the figure behind its bright outline stays. Run on the pulled frames
# (anim/bot_kk/fatal_<clip>) before cut-avatar; it eats dark bodies as dim as the smoke, so limit it to the frames
# after the figure is covered (art/enemies/FATALITIES.md, `desmokeNN`).
$ErrorActionPreference = 'Stop'
$Dir = (Resolve-Path $Dir).Path; Set-Location (Split-Path (Split-Path $PSScriptRoot))
$tmp = Join-Path $env:TEMP ('desmoke_' + [guid]::NewGuid().ToString('N').Substring(0, 8))
foreach ($fr in Get-ChildItem $Dir -Filter *.png) {
  if (Test-Path $tmp) { Remove-Item $tmp -Recurse -Force }; New-Item -ItemType Directory $tmp | Out-Null; Copy-Item $fr.FullName $tmp
  & .\tools\art\deplate-black.ps1 -Dir $tmp -Hi $Hi -Tol 30 -Chroma $Chroma -Plate $fr.Name -Outside | Out-Null
  Copy-Item (Join-Path $tmp $fr.Name) $fr.FullName -Force }
Remove-Item $tmp -Recurse -Force
"desmoked $Dir (Hi $Hi, Chroma $Chroma)"
