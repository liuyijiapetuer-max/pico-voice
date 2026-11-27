# 交卷候选包对账（SourceCommit `11c3abf`）· 2026-11-27 Asia/Shanghai

工程目录：`G:\minimaxworkspace\pico-sonosphere`（公开仓库 `pico-voice`，分支 `main`）。本轮开始时 HEAD = `11c3abf`（工程线 11-27 的 MIDI/麦克风接线与用户 WAV 原切片试听），parent = `38d8fd4`，祖先含 V3.0 首期叠合增量 `d304342`。

## 一、本轮唯一待办项

**重新打包交卷候选 APK 并重做 Commit ↔ APK 对账，同步 README 对账段，落盘证据。**

选它的依据：

- 优先级＝交卷阻塞项。11-27 之前磁盘上的 `app-debug.apk` 还是 2026-11-17 12:55 打的那一包（SourceCommit `a8ba136`），**既不含 V3.0 叠合增量 `d304342`，也不含 `11c3abf` 的 MIDI/麦克风接线与用户 WAV 原切片试听**。交卷若交这份包，README 描述的功能与包内实际内容对不上。
- 里程碑 gate：2026-11-27 ≤ 2026-12-05，功能面冻结期。本轮**只打包、不加任何功能**，属"只修阻塞交卷的问题"。
- 顺带必须同轮修掉的重犯风险：上轮刚把 README 对账段订正成真实数值，本次打包会再次作废它；不同步就会原样重犯"文档写旧值"的错。

## 二、打包（离线，未碰设备）

命令：`gradle 8.13 --no-daemon :audio-core:test :app:assembleDebug --rerun-tasks --console=plain`

| 项 | 值 |
|---|---|
| 结果 | **BUILD SUCCESSFUL in 1m 10s** |
| 任务计数 | `40 actionable tasks: 40 executed`（全部实跑，非缓存命中） |
| 退出码 | 0（实测 `ELAPSED_SEC=70`） |
| 完整日志 | `gradle-assemble-debug.log` |

单测（同一轮实跑，JUnit XML mtime **2026-11-27 10:32:02**）：**12 个测试类 / 101 例，failures 0、errors 0、skipped 0**，与工程线 11-27 落盘件的 101 例一致。12 份 XML 已存 `tests/`。

明细（均 0 失败 0 错误 0 跳过）：AnalysisEngineTest 12、CorrectionPreviewTest 8、EvaluationPolicyTest 4、EventCountabilityTest 5、IndeterminateSuggestionTest 5、LiveInputTest 10、PassageReviewTest 15、SpatialOverlayTest 10、StageMappingTest 8、StrictUserWavHeaderTest 8、UserImportCoordinatorTest 6、UserWavImportTest 10。

## 三、Commit ↔ APK 对账（2026-11-27 实读）

| 项 | 值 |
|---|---|
| 打包 SourceCommit | `11c3abf`（HEAD；含 `d304342` 的 V3 叠合 + MIDI/麦克风接线 + 用户 WAV 原切片试听） |
| 产物路径 | `app/build/outputs/apk/debug/app-debug.apk` |
| 独立副本 | `reports/apk-reconcile-v3-20261127/app-debug-11c3abf.apk`（哈希与默认输出一致） |
| 字节数 | **31,996,087** |
| SHA256 | **`D534B4D21921EB4D8A6152DEE2C7D7076BAB8BCBB8DC22EF9354A16AD684C949`** |
| mtime | **2026-11-27 10:32:09**（Asia/Shanghai） |
| 包名（aapt 实测） | `com.spatialcoach.soundarchitecture` |
| application-label | 声之建筑 |
| versionCode / versionName | 1 / 1.0 |
| 启动 Activity | `com.spatialcoach.soundarchitecture.platform.LaunchActivity` |
| 权限 | `android.permission.RECORD_AUDIO` |
| uses-feature | `android.software.midi` = not required |
| sdkVersion / targetSdkVersion | 35 / 35 |

## 四、包内内容验证（不装机也能证明「包里确有当前源码」）

- dex 条目 10 个（`classes.dex` … `classes10.dex`）。
- 在 dex 字符串层检索到：`SpatialOverlay`、`OverlayCoachSection`、`EvaluationPolicy`、`CorrectionPreview`、`LiveCaptureCoordinator`、`MidiTakeFactory`、`MicrophoneTakeFactory`、`MidiDeviceSource`、`UserTakeFactory`、`PcmClip`、`AnalysisBus`、`com.spatialcoach.soundarchitecture`。
  ⇒ 该包**确实含 V3 叠合与 `11c3abf` 的接线代码**，不靠 README 说法推定。
- 反向对照：`com.spatialcoach.sonosphere`（暗房包名）与 `Sonosphere` 均 **NOT_FOUND** ⇒ 与《曝光暗房》无串包。
- 原始输出：`aapt-badging.txt`、`dex-class-check.txt`。

## 五、上一代磁盘包的下落

- 本轮 `assembleDebug` 把默认输出从 SourceCommit `a8ba136` 的包换成 `11c3abf` 的包（旧的已被覆盖，属预期）。
- 覆盖前已复核 `a8ba136` 那代的独立副本 `reports/practice-review-apk-20261117-1255/app-debug-a8ba136.apk`（31,914,722 B、SHA256 `582A647D…B070C`）与文档一致、完好。
- 更早的 ee1ab40 包（31,688,250 B、SHA256 `EF774371…0AE3D`）两份独立副本仍在，未受影响。
- 所有 `.apk` 副本都被 `.gitignore` 的 `*.apk` 忽略，仓库内无任何二进制。

## 六、明确未做（不得据此推断）

- **未安装、未启动、未 force-stop、未 adb、未接触 emulator-5554 与头显**：10:3x 属交易时段（09:15–11:30），档内禁止客户端交互验证，本档＝离线工程。
- 未跑新的 30 分钟稳定性，未做用户对照实验，未真麦实测、未接真实 MIDI 设备、未录屏。
- ⇒ 这个候选包只证明「**包已产出、且确实含当前源码**」，**不等于设备验收**：不能继承 `8ba442c` 的官方稳定性结论，不能声称完成 W4，也不能写成「已在头显上验证的实时拾音」。
- aapt 实测列出 `uses-feature: android.hardware.microphone`（未标 not-required，由 `RECORD_AUDIO`/`AudioRecord` 隐式引入）。是否影响目标设备安装，需实机确认。
- 未 push（未经 hommi 明确指令不推送）。

## 七、工作区遗留（历史遗留，非本轮产生，本轮未处理）

`git status` 仍有两处未跟踪项，均为 11-17 对账件写明「应保留」的遗留物：`reports/m2-ee1ab40-emulator-20261117-0028/logs/logcat-launch-smoke.txt`、`stability/aborted-20261112-080847-interrupted/`。本轮不删、不入库，也未改 `.gitignore`。

## 八、下一步候选（按优先级，≤3 条）

1. **装机与最小演示回归**（需非交易时段窗口）：安装本候选包、走一遍 90 秒演示提纲；emulator-5554 与《曝光暗房》共用，安装前先 force-stop 暗房，**切勿用本包装到 `com.spatialcoach.sonosphere`**。
2. **交卷清单对齐（12-12 前）**：把 APK 哈希、包名、Stage id、演示脚本路径、已验证／未验证清单逐项对齐成一份交卷用清单。
3. **30 分钟稳定性**：视剩余时间与设备占用，在 12-16 前跑一轮新的稳定性并单独对账，不继承旧结论。
