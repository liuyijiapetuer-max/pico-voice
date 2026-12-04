# 声之建筑

> 赛道：最佳沉浸内容创作。开发模式：Unity OpenXR，Full Space。参赛工程是 `UnitySoundRoom/`。
> 一间房间，四个声部：音高、节奏、音量、音色。编辑器里按住鼠标右键转头，左右声跟着变。
> 真机头动尚未复核。听不出左右之前，不要把这条改回 Spatial 赛道。
> 下面的 Kotlin `:audio-core` 是测量参考，不是沉浸赛道的安装包。`claimFixed` 仍为 false。

实时声音可视化：同一套分析引擎，服务专业调音和乐器初学者。Kotlin 工程保持包名 `com.spatialcoach.soundarchitecture`，不并入《曝光暗房》。仓库里的《声之建筑-落地方案.pdf》是历史文档，不再作为实现目标。

## 当前范围（M2 + V3.0 首期增量）

- 可单测的分析内核（`:audio-core`）：单音音高（音分）、全频谱、动态、起音/节奏提示。不做复调识别，不做自动跟谱。
- 默认演示走**文件回放**（应用私有目录里的合成音轨，不含商业歌曲）。用户可在练习窗手动开始麦克风单音采集（Android `AudioRecord`）或标准 MIDI 采集（`MidiManager`：USB 或系统已枚举的蓝牙 MIDI）。这是软件接线，**不能**写成已在头显上验证的实时拾音或设备验收。权限失败、设备缺失会明确提示，不会改用未标明的预录冒充实时。默认启动链路仍不自动开麦。
- 同一套分析结果，一个开关两种模式。专业模式给出音分、频谱、动态的刻度或数值；练习模式只保留音准、节奏、强弱和一句人话。
- 主舞台：已接受的源码把现有 36 带按同一把 StageMapping 尺排成可走入的声音房子（低频地基、中频墙、高频屋顶），不是一块只能点选的平面板；Android 侧候选包仍停在 `11c3abf`，未按 `510a4e4` 重打，包内仍是更早的前方扇面（该包现为**测量参考侧**，不是参赛包）。目标音是空间里的位置，音准误差用上下和左右的空间偏移表示。V3 另在默认桌面尺度（约 1.2 米宽）上叠合参考白线框与实际青色实体，偏差用香槟金提示。默认摆放**不是**已完成的实体乐器真机锚定，禁止写成已遮挡或已对准真实琴键。右侧频谱窗、左侧动态窗、下方练习提示窗，启动后会错开打开。不是 24 柱回放，也不是纯灯光秀。
- 评价口径：MIDI 只核对准键音符及时间，不评价声学音准；麦克风单音模式才评价声学音准。实时采集成功后会写入来源与置信度（MIDI 不发布音分）。这仍不是头显验收。
- 选中构件后才展开音分或毫秒；可对参考与实际做 A/B 试听。用户导入的 WAV 会保留原波形，「实际」试听播放该音的原音频切片，而不是按分析音高重新合成。若某次导入没有原切片，会明确说明实际不可试听。重奏会保留前次轮廓。漏音显示为空缺，低置信度为虚线并标「未知」。禁止用时间拉伸掩盖节奏错误。实时采集不写入用户第一遍/重奏导入槽，也不接入专业修音。
- 已接受的功能代码基线是 `510a4e4`（完整 SHA `510a4e4171d304204b976785e4e4172a05c843a3`）：在先前频带墙带限对象音与叠合构件试听（同一路 `SpatialClipPlayer`）之上，把现有 36 带排成声音房子，并加缺陷墙接线。这是代码 + JVM 单测 + compile，**不是头显验收，完成度 0**。其后是文档口径订正；不要把尚未产生的新文档 SHA 写成功能代码 SHA。仍只有一路 `SpatialClipPlayer` / 一条 AudioTrack，不能把「附近多面同时出声」写成已达成。缺陷墙只用专业模式已有且足够的 BAND_ENERGY 证据，否则空/不可用；`claimFixed` 仍为 false；未另做专业分。走近依赖官方头显位姿与舞台坐标同系，未头显验收。不能写成「声像已跟墙或砖走」「可绕建筑行走耳听」或专业修音已达成。
- 一键正交视图只旋转轨道根节点（侧视 / 俯视），不是已验证的相机锚定。交互默认控制器射线；手势跟随尚未通过稳定性测试。
- 专业修音预览仍是实验室夹具上的保守处理，`claimFixed` 保持为 false，不是已完成的专业自动修音。

## 演奏复验

练习窗区分两件事：用户把自己演奏的 WAV 导入为第一遍/重奏并比较；以及独立的内置合成示范（不能当作用户成果）。

- 参考固定为 `practice-melody-v1`（120 BPM，原点 0 ms，四拍谱面目标 A4–C5–G4–E4）。不支持其他曲目。导入前必须确认同一参考；未确认不会把任意文件标成该片段。
- 用户路径：确认参考 →「导入第一遍」/「导入重奏」（系统文档选择器，只读用户授权的文件）→「比较第一遍与重奏」。界面显示文件名、来源（录音文件分析，不是实时采集）、参考和时间窗口。开头静音不会自动裁掉，也不会平移对齐。同一槽位新的导入会作废在途旧请求（按请求代次，迟到结果不能覆盖新文件）；失败不会把旧成功写回。恢复示范、播放参考、取消确认参考也会使在途导入失效。不同槽位互不影响。
- 只接受 PCM16 单声道 44.1 kHz 的 WAV。解码先根据 WAV 头的 data 大小和帧率检查 20 秒时长，超时不读采样；另外仍保留 3 MB 读入上限，避免声明时长短但容器很大的文件占满内存。格式不支持、文件过大或过长、无法对齐时给出原因，**不会回退到合成示范**。系统选择器沿用 PICO 官方样例的 `ActivityResultContracts.OpenDocument()`，本机尚未做设备点按验收。
- 「第几拍」只在有显式 BPM 和原点时填写。判断赶拍/拖拍请看「相对同处理参考」的差值：参考自身经同一分析后，后三音大约早 36–38 ms，节奏平均偏差约 28 ms。相对谱面的原始时差会保留，不偷偷减整段统一延迟，也不能把绝对时差直接写成用户赶拍。
- 最近律音（当前帧音准靠近哪个十二平均律音）和谱面目标（练习谱既定音）在界面上分开标注。错音与匹配覆盖率单列；缺音/多音仅在分段可判定时显示确定数字，不可判定时不显示数字，建议也不写确定缺/多音、错漏推断或改善结论，并说明无法判定及重录条件。对准音的平均音分不含错音，不能当作整体改善。缺音过多时拒绝改善结论。
- 只做单旋律。相邻同音需要可观察的起音或足够无声分隔才能给出确定缺/多音；短间隔合并、连续同音重新起奏、滑音或不够稳定时标为不可判定，不会按期望音数强行切开。不做复调，也不自动跟谱。舞台拖动只是查看，不是 DSP 修音。实时麦/MIDI 是可手动触发的软件接线，不是已验证的头显真麦验收。
- 内置合成示范有独立按钮（含漏音示范），只用于预览分析，不会写入用户第一遍/重奏。预录音必须在画面明确标注。
- 验证方式（不要跑 `assembleDebug`，以免覆盖现有 ee1ab40 APK）：


```powershell
$env:JAVA_HOME='E:\software\Dev\androidstudio\androidStudio\jbr'
$env:ANDROID_HOME='C:\Users\11574\AppData\Local\Android\Sdk'
$gradle='G:\minimaxworkspace\pico-spatial-2026\prototype\gradle-dist\gradle-8.13\bin\gradle.bat'
Set-Location 'G:\minimaxworkspace\pico-sonosphere'
& $gradle --no-daemon :audio-core:test :app:compileDebugKotlin --console=plain
```

证据见 [reports/practice-review-20261117/](reports/practice-review-20261117/)（内核/示范）、[reports/practice-review-user-wav-20261117/](reports/practice-review-user-wav-20261117/)（用户 WAV 导入）与 [reports/practice-review-gates-20261117/](reports/practice-review-gates-20261117/)（导入代次门、缺/多音可判定性、WAV 头时长预检）、[reports/practice-review-indeterminate-advice-20261117/](reports/practice-review-indeterminate-advice-20261117/)（不可判定建议不得写确定缺/多音）。V3 叠合与口径单测见 `:audio-core` 的 `SpatialOverlayTest`、`EvaluationPolicyTest`。V3 输入接线与原切片试听见 `LiveInputTest` 以及 [reports/v3-input-listen-20261127/](reports/v3-input-listen-20261127/)。本项未装机、未头显验收、未出新 APK、未跑新的 30 分钟稳定性，也未做用户对照实验。官方 30 分钟稳定性仍以历史提交 `8ba442c` 为准，新源码不继承那次通过。

文案把「能演示」和「已真机验证」分开。下面的操作说明是模拟器上的文件回放演示，模拟器没有真麦。

## 构建与安装

需要本机已安装 Android SDK 与 PICO Spatial SDK 6.1。若 `gradlew` 下载发行版超时，改用本机已有的 Gradle 8.13。

```powershell
$env:JAVA_HOME='E:\software\Dev\androidstudio\androidStudio\jbr'
$gradle='G:\minimaxworkspace\pico-spatial-2026\prototype\gradle-dist\gradle-8.13\bin\gradle.bat'
Set-Location 'G:\minimaxworkspace\pico-sonosphere'
& $gradle --no-daemon :audio-core:test :app:assembleDebug --console=plain

$apk='G:\minimaxworkspace\pico-sonosphere\app\build\outputs\apk\debug\app-debug.apk'
Get-FileHash -Algorithm SHA256 $apk
git rev-parse HEAD
```

把上面的 Commit 和 SHA256 记在一起，作为 Commit ↔ APK 对账。然后安装启动：

```powershell
$env:PICO_HOME='C:\Users\11574\AppData\Local\PICO\sdk'
$cli='G:\minimaxworkspace\pico-spatial-2026\tools\node_modules\.bin\pico-cli.cmd'
# 若同一台模拟器上《曝光暗房》（com.spatialcoach.sonosphere）已在 Stage 中，先强制停止，切勿用本包装到那个包名上。
& $cli app install $apk -r
& $cli app launch com.spatialcoach.soundarchitecture
```

## 操作说明（模拟器 · 文件回放）

1. 启动后进入 SOUNDARCHITECTURE Stage。画面会自动开始回放合成音轨，前方扇面随频谱起伏，中央音高尺上有目标音（绿）和当前音（琥珀）两个位置。前方另有一条约 1.2 米宽的参考轨道（白色线框，A4–C5–G4–E4）。画面会标明这是预录音 / 文件回放。
2. 约两秒后依次打开三扇副窗：右边是频谱（专业模式带 Hz 刻度），左边是动态（专业模式带 dBFS 刻度和数值），下边是练习提示（音准、节奏、强弱、一句人话，以及叠合选中后的音分/毫秒与 A/B 试听）。
3. 点舞台下方「专业 / 练习」或练习窗里的切换，在两种模式之间转换。练习模式会收起专业刻度，只保留更简单的提示。
4. 默认输入是文件回放（合成音轨）。练习窗可手动开始麦克风单音或 MIDI 采集，须先确认固定练习谱；这是软件接线，模拟器或没有设备时会明确提示，不得说成已头显验证。可用控制器射线点选轨道构件，再试听参考或实际（用户导入 WAV 的「实际」为原切片）；「一键正交视图」只改变轨道摆放。
5. 无需把手离开「乐器」去频繁操作：演示会自动播；模式开关是一次性切换。手势跟随不是已通过稳定性测试的交互。
6. 本候选包（SourceCommit `11c3abf`）已于 2026-11-28 在 emulator-5554 完成装机与最小演示回归：专业／练习模式切换、三扇副窗、V3 叠合区与一键正交视图均实测可用，全程无致命错误，证据见 [reports/emulator-regression-20261128/](reports/emulator-regression-20261128/)。**未做头显、真机、真麦、MIDI 设备与 30 分钟稳定性**，不得写成已验收。

若同一台模拟器上《曝光暗房》（`com.spatialcoach.sonosphere`）已在 Stage 中，请先强制停止该应用再启动本应用，否则启动检查可能失败。两个应用包名不同，不要互相覆盖安装。

## Commit ↔ APK 对账（M2）

历史官方通过仍以已推送的 M2 提交 [`8ba442c148c2b7c3b6d9992bca212347a9e949a3`](https://github.com/liuyijiapetuer-max/pico-voice/commit/8ba442c148c2b7c3b6d9992bca212347a9e949a3) 与 [stability/report-20261112-085904.md](stability/report-20261112-085904.md) 为准（emulator-5554，文件回放，不是头显，也不是继承任何旧通过）。当时对账的 SHA256 是 `287009CBC2764E2F2C7E37E2019C0BC8893549F68DE032C85E71DC49356E5D1A`，完整表格见 [reports/m2-commit-apk.md](reports/m2-commit-apk.md)。

**当前磁盘上的** `app/build/outputs/apk/debug/app-debug.apk` 是 2026-11-27 10:32:09（Asia/Shanghai）打包的 **Android 侧候选包（测量参考侧，非参赛包）**，SourceCommit `11c3abf`（含 V3.0 首期叠合增量 `d304342`、MIDI/麦克风软件接线与用户 WAV 原切片试听）：字节数 31,996,087，SHA256 为 `D534B4D21921EB4D8A6152DEE2C7D7076BAB8BCBB8DC22EF9354A16AD684C949`，aapt 实测包名 `com.spatialcoach.soundarchitecture`、标签「声之建筑」，完整对账见 [reports/apk-reconcile-v3-20261127/README.md](reports/apk-reconcile-v3-20261127/README.md)。

- 这个包**只证明「包已产出、且确实含当前源码」**（dex 层已验到 `SpatialOverlay` / `LiveCaptureCoordinator` / `MidiTakeFactory` 等类，暗房包名与类名 NOT_FOUND）。**2026-11-28 已在模拟器 emulator-5554 装机并完成最小演示回归**（见 [reports/emulator-regression-20261128/](reports/emulator-regression-20261128/)）：三扇副窗、专业／练习模式切换、V3 叠合区与一键正交视图均实测可用，全程无致命错误。**仍未做头显、真机、真麦与 MIDI 设备**；30 分钟稳定性已跑（见下条），但那是**模拟器文件回放**，不能写成「已在头显上验证」。
- **30 分钟稳定性（2026-11-29）绑定的就是这个候选包**：SourceCommit `11c3abf`、被测 APK 31,996,087 B / SHA256 `D534B4D2…684C949`、设备 emulator-5554（**模拟器，不是头显**）、输入为文件回放；崩溃 0、ANR 0、119 次采样进程全程存活、PSS 稳态平坦 ⇒ 脚本判据**通过**。报告见 [stability/report-20261129-103047.md](stability/report-20261129-103047.md) 与 [reports/stability-30min-20261129/](reports/stability-30min-20261129/)。**这不是头显验收，也不继承 `8ba442c` 之外的任何旧结论。**
- **待处置（口径更新于 2026-12-02）**：候选包仍停在 SourceCommit `11c3abf`（磁盘 APK 仍是 2026-11-27 那份，SHA256 `D534B4D21921EB4D8A6152DEE2C7D7076BAB8BCBB8DC22EF9354A16AD684C949`），**未按 `510a4e4` 重打**。已接受的功能代码基线是 `510a4e4171d304204b976785e4e4172a05c843a3`（短 SHA `510a4e4`，代码 + JVM + compile，不是头显验收，完成度 0）；其后是文档口径订正。不要把尚未产生的新文档 SHA 写成功能代码 SHA。相对候选包，除原先未进包的状态上色、叠合按最近焦点试听、修音残差示意、频谱窗点选 FAN probe、频带墙带限对象音与叠合构件试听外，又补了声音房子布局与缺陷墙接线，均**未进包、未装机验证**。交卷前须重打并重跑 30 分钟稳定性（**两者必须成对做**，只重打会让新包零绑定证据），或明确写明这一差距。官方 30 分钟稳定性仍只绑定 `8ba442c`；候选包上那次模拟器 30 分钟不升格为官方，也不覆盖 `510a4e4` 新源。处置方案见交卷清单第三节。
- **参赛面切换登记**见 [reports/submission-surface-switch-20261204/](reports/submission-surface-switch-20261204/)：参赛面已切到 Unity OpenXR `UnitySoundRoom/`，Android 侧材料降级为测量参考；新参赛面缺口＝**本机无 Unity 编辑器、构建不出参赛包**、零包身份对账、零稳定性、头显验收缺位。
- **Android 侧材料（测量参考）**：[交卷清单](reports/submission-checklist-20261130/)（包身份／已验证与未验证边界／必做清单）、[说明文档](reports/submission-brief-20261201/)（定位、机制、验证矩阵、边界声明）、[演示脚本与评委问答](reports/submission-script-20261202/)（逐分钟操作与实机原文、11 组问答、8 条红线）。**参赛面的说明与路演脚本以根目录 `提交说明.md`、`路演脚本-90秒.md` 为准。**
- 上一代磁盘包（SourceCommit `a8ba136`，31,914,722 B，SHA256 `582A647D…B070C`）已被本轮打包替换，其独立副本 `reports/practice-review-apk-20261117-1255/app-debug-a8ba136.apk` 在覆盖前复核完好。
- 更早的 ee1ab40 包（31,688,250 B，SHA256 `EF774371…0AE3D`）独立副本仍在 `reports/practice-review-apk-20261117-1255/app-debug-ee1ab40.apk` 与 `reports/m2-ee1ab40-emulator-20261117-0028/apk/app-debug-ee1ab40.apk`。
- 这些 APK 副本都是 `.gitignore` 忽略项（`*.apk`），仓库里没有任何二进制。

V3.0 首期叠合增量之后，又补了 MIDI/麦克风软件接线与用户 WAV 原切片试听（见 `reports/v3-input-listen-20261127/`）。**Android 侧候选包（见上；测量参考侧）已在模拟器装机并跑满 30 分钟稳定性（见上），但未做用户对照或真机录屏/头显验收**，不能继承上述历史通过结论，也不能声称已完成 W4。要把「能演示的软件接线」和「已在设备上验证」分开写。
