param(
  [int]$MaxPass = 4
)
$ErrorActionPreference = 'Stop'

$base = 'G:\minimaxworkspace\pico-sonosphere\reports\review-20261204'
$src = Join-Path $base '声之建筑-修改意见.html'
$resolved = Join-Path $base '声之建筑-修改意见.resolved.html'
$pdf = Join-Path $base '声之建筑-修改意见.pdf'
$hdr = Join-Path $base 'tpl-header.html'
$ftr = Join-Path $base 'tpl-footer.html'
$py = 'E:\software\Dev\python\python.exe'
$node = 'C:\Program Files\nodejs\node.exe'

# 定位 PDF skill 的渲染器（插件缓存路径带哈希，按 glob 找）
$renderer = Get-ChildItem -Path 'F:\minimaxData\.minimax\v2\plugin-cache\official' -Recurse -Filter 'render_html.cjs' -ErrorAction SilentlyContinue |
  Where-Object { $_.FullName -match 'skills[\\/]pdf[\\/]scripts' } |
  Select-Object -First 1 -ExpandProperty FullName
if (-not $renderer) { throw 'render_html.cjs not found' }
Write-Host "RENDERER=$renderer"

function Render-Pdf([string]$inFile) {
  & $node $renderer --in $inFile --out $pdf --format A4 --margin '16mm 13mm 14mm' --wait 3000 --header $hdr --footer $ftr | Select-Object -Last 1
}

Write-Host '=== pass 1: 渲染占位版，取命名目的地 ==='
Render-Pdf $src

$prev = ''
for ($i = 1; $i -le $MaxPass; $i++) {
  Write-Host "=== resolve pass $i ==="
  & $py (Join-Path $base 'resolve_review_toc.py') resolve | Select-Object -Last 3
  $map = Get-Content (Join-Path $base 'toc_map.json') -Raw -Encoding UTF8
  if ($map -eq $prev) { Write-Host 'TOC MAP STABLE'; break }
  $prev = $map
  Write-Host "=== render pass $i (resolved) ==="
  Render-Pdf $resolved
}

Write-Host '=== 最终渲染 ==='
Render-Pdf $resolved

Write-Host '=== 注入书签 ==='
& $py (Join-Path $base 'resolve_review_toc.py') outline | Select-Object -Last 1

Write-Host '=== 自检 ==='
& $py (Join-Path $base 'verify_review_pdf.py')

Write-Host '=== 栅格化 ==='
& $node (Join-Path $base 'rasterize_review.cjs') | Select-Object -Last 1

Write-Host "PDF=$pdf"
Get-Item $pdf | Select-Object Name, Length, LastWriteTime | Format-Table -AutoSize | Out-String -Width 120
