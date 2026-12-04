# verify-contest-face.ps1 — 声之建筑参赛面验收闸门（0 token，可重复跑）
#
# 三件事：
#   1. 编译校验 + 规则自检（关卡文案、瞄准选择、舞台几何）必须全绿
#   2. 参赛面必须带的资源必须都在（材质、字体、采样、混音器、着色器 GUID 配对）
#   3. 场景必须进了构建列表
# 任一条不过就退出码非零，供计划任务或 CI 挂钩。
#
# 用法：pwsh -NoProfile -ExecutionPolicy Bypass -File tools\verify-contest-face.ps1
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent (Split-Path -Parent $PSCommandPath)
$unity = Join-Path $root 'UnitySoundRoom'
$problems = New-Object System.Collections.Generic.List[string]
$notes = New-Object System.Collections.Generic.List[string]

function Step([string]$name) { Write-Output ''; Write-Output "── $name ──" }
function Ok([string]$text) { Write-Output "  OK   $text" }
function Bad([string]$text) { Write-Output "  FAIL $text"; $problems.Add($text) }

# ── 1. 编译校验与规则自检 ────────────────────────────────────────────────
Step '1 编译校验与规则自检'
$proj = Join-Path $root 'tools/unity-compile-check/UnityCompileCheck.csproj'
Push-Location $root
try {
    $out = dotnet run --project $proj -v q --nologo 2>&1 | Out-String
    $code = $LASTEXITCODE
} finally {
    Pop-Location
}
$out -split "`r?`n" | Where-Object { $_ -match '^(PASS|FAIL)' } | ForEach-Object { Write-Output "  $_" }
if ($code -ne 0) { Bad "自检程序退出码 $code" } else { Ok '关卡文案 / 瞄准选择 / 舞台几何 全部通过' }

# ── 2. 必须带的资源 ──────────────────────────────────────────────────────
Step '2 参赛面资源'
$required = @(
    'Assets/Resources/SoundRoomSurface.mat',
    'Assets/Resources/SoundRoomUnlit.mat',
    'Assets/Resources/SoundRoomChinese.ttf',
    'Assets/Resources/RoomMixer.mixer',
    'Assets/Resources/Audio/string.wav',
    'Assets/Resources/Audio/metal.wav',
    'Assets/Resources/Audio/metal_late.wav',
    'Assets/Resources/Audio/wood.wav',
    'Assets/Resources/Audio/glass.wav',
    'Assets/SoundRoom/Shaders/SoundRoomSurface.shader',
    'Assets/SoundRoom/Shaders/SoundRoomUnlit.shader',
    'Assets/Scenes/SampleScene.unity'
)
foreach ($rel in $required) {
    $full = Join-Path $unity $rel
    if (Test-Path -LiteralPath $full) { Ok $rel } else { Bad "缺资源 $rel" }
}

# ── 3. 着色器与材质的 GUID 必须配对 ──────────────────────────────────────
Step '3 着色器引用'
$shaderGuid = $null
$shaderMeta = Join-Path $unity 'Assets/SoundRoom/Shaders/SoundRoomSurface.shader.meta'
if (Test-Path -LiteralPath $shaderMeta) {
    $m = Select-String -Path $shaderMeta -Pattern '^guid:\s*(\S+)' | Select-Object -First 1
    if ($m) { $shaderGuid = $m.Matches[0].Groups[1].Value }
}
if (-not $shaderGuid) {
    Bad 'SoundRoomSurface.shader.meta 没有 guid'
} else {
    $mat = Join-Path $unity 'Assets/Resources/SoundRoomSurface.mat'
    if (Test-Path -LiteralPath $mat) {
        $hit = Select-String -Path $mat -Pattern ([regex]::Escape($shaderGuid))
        if ($hit) { Ok "材质指向着色器 $shaderGuid" } else { Bad 'SoundRoomSurface.mat 没有指向新着色器的 GUID' }
    }
    $meta = Join-Path $unity 'Assets/Resources/SoundRoomSurface.mat.meta'
    if (Test-Path -LiteralPath $meta) { Ok '材质有 .meta（GUID 稳定）' } else { Bad 'SoundRoomSurface.mat 缺 .meta' }
}

# ── 4. 场景进构建列表 ────────────────────────────────────────────────────
Step '4 构建列表'
$ebs = Join-Path $unity 'ProjectSettings/EditorBuildSettings.asset'
if (Test-Path -LiteralPath $ebs) {
    $hit = Select-String -Path $ebs -Pattern 'Assets/Scenes/SampleScene.unity'
    if ($hit) { Ok 'SampleScene 在构建列表里' } else { Bad 'SampleScene 不在构建列表里' }
} else {
    Bad '找不到 EditorBuildSettings.asset'
}

# ── 5. 结论 ──────────────────────────────────────────────────────────────
Step '结论'
if ($problems.Count -eq 0) {
    Write-Output '  机器闸门：全绿。'
    Write-Output '  这一步只证明脚本能编译、规则与几何自洽、资源齐、场景已入构建。'
    Write-Output '  画面好不好、听感对不对，必须在有 Unity 的机器上装机验收（见报告清单）。'
    exit 0
}
Write-Output "  机器闸门：$($problems.Count) 项没过。"
$problems | ForEach-Object { Write-Output "   - $_" }
exit 1
