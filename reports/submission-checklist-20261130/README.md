# 《声之建筑》交卷清单（2026-11-30）

**一句话结论**：交卷包候选 = SHA256 `D534B4D2…684C949`（SourceCommit `11c3abf`），已在模拟器完成装机回归与 30 分钟稳定性（脚本判据通过）；**但 HEAD 已多一个提交 `f3d6fc3` 未进包** ⇒ 交卷前必须重打并重跑稳定性，或明确以现包交卷并写明差距。

工程目录 `G:\minimaxworkspace\pico-sonosphere`（公开仓库 `pico-voice`，分支 `main`）。交卷截止 **2026-12-19 09:00（Asia/Shanghai）**。

> **口径更新（2026-12-01）**：第三节写的「候选包落后于 HEAD **一个**提交 `f3d6fc3`」**已过期**。先前注记「截至 00:19 HEAD 已到 `8f437f3`、落后 5 个提交」对**远程**仍部分成立：`origin/main` 仍是 `8f437f3`，本地提交尚未 push，不要把远程 main 写成已经是 `af05f8b`。已接受的功能提交是 `af05f8b0fbb3c8cc2065d79a8bafb9aa78a102fa`（短 SHA `af05f8b`，代码 + JVM + compile，不是头显验收，完成度 0）。候选包仍停在 `11c3abf`（磁盘 APK 仍是 2026-11-27 那份，SHA256 `D534B4D21921EB4D8A6152DEE2C7D7076BAB8BCBB8DC22EF9354A16AD684C949`），**未按 `af05f8b` 重打**。相对候选包，除原先未进包的频谱窗点选 FAN probe、修音残差示意、状态上色、叠合按最近焦点试听外，又补了频带墙带限对象音与叠合构件试听（同一路 `SpatialClipPlayer`），均**未进包、未装机、未头显验收**。第三节的**处置方案不变**：重打与重跑 30 分钟稳定性必须成对做、安排在非交易窗口、别拖到 12-18。官方 30 分钟仍只绑定 `8ba442c`。面向评审的说明文档见 `reports/submission-brief-20261201/README.md`。

## 一、交卷包身份（2026-11-30 离线复验）

| 项 | 值 | 复验方式 |
|---|---|---|
| applicationId / namespace | `com.spatialcoach.soundarchitecture` | aapt dump badging（今日复验一致） |
| application-label | 声之建筑 | 同上 |
| 启动 Activity | `com.spatialcoach.soundarchitecture.platform.LaunchActivity` | 同上 |
| versionCode / versionName | 1 / 1.0 | 同上 |
| PICO Stage id / style / upperlimb | `SOUNDARCHITECTURE` / 1 / 1 | AndroidManifest.xml |
| 候选包字节数 | **31,996,087** | 磁盘实读 |
| 候选包 SHA256 | **`D534B4D21921EB4D8A6152DEE2C7D7076BAB8BCBB8DC22EF9354A16AD684C949`** | 磁盘实读，与 11-27 对账值逐字一致 |
| 候选包 mtime | 2026-11-27 10:32:09 | 磁盘实读 |
| 候选包 SourceCommit | `11c3abf` | 打包时 HEAD |
| 候选包独立副本 | `reports/apk-reconcile-v3-20261127/app-debug-11c3abf.apk`（哈希一致；`.gitignore` 不入库） | 实读存在 |
| 磁盘默认输出 | `app/build/outputs/apk/debug/app-debug.apk` | 实读 |
| 旧包副本（备查） | `a8ba136`：`reports/practice-review-apk-20261117-1255/app-debug-a8ba136.apk`；`ee1ab40`：同目录 + `reports/m2-ee1ab40-emulator-20261117-0028/apk/app-debug-ee1ab40.apk` | 实读存在 |

## 二、源码提交序列（`main`）

`8ba442c` 官方 M2 通过（历史稳定性只绑它）→ `0145545` S1+S3 修音夹具 → `d304342` V3 叠合 → `11c3abf` MIDI/麦克风接线与用户 WAV 原切片试听 → `869bcb5` 对账订正 → `91b14f2` 装机与最小演示回归 → `6651806` 30 分钟稳定性 → **`f3d6fc3` 状态文案按严重度上色（+304 行，含 `StatusTone` 与其单测；未进包）**

## 三、★ 待处置：候选包落后于 HEAD

- **差距**：`11c3abf` → `f3d6fc3` 共 5 文件 +304/-4 行（`CoachWindowContent`、`OverlayCoachSection`、`WindowTheme`，新增 `StatusTone.kt` 与 `StatusToneTest.kt`）。属**状态文案着色与颜色逻辑**，不改分析内核、不改评价口径。
- **后果**：① 交上去的包与公开仓库 HEAD 不是同一份源码；② 30 分钟稳定性与装机回归都绑定 `D534B4D2`，新包必须重跑才有绑定证据。
- **处置（择一，交卷前必须完成）**
  - **推荐**：挑一个非交易时段窗口（15:00 后或周末）一次性做完「重打 → 30 分钟稳定性 → 重做对账 → 更新本清单」，**不要拖到 12-18 冻结日**。
  - 退路：以 `D534B4D2` 交卷，并在交卷说明写明「该包对应 `11c3abf`；HEAD 的 `f3d6fc3` 仅状态文案上色、未进包」。诚实但会被追问。
  - **不建议**：只重打不重跑稳定性 —— 新包将没有任何稳定性绑定证据。

## 四、已验证 / 未验证（交卷文档须照抄这张表）

**已验证**（模拟器 `emulator-5554`，文件回放／合成音轨）

- 装机与启动：安装 Success，Stage `SOUNDARCHITECTURE` 起来，三扇副窗有真实读数
- V-03 专业模式同时可见音高／频谱／动态；V-04 练习模式收起专业刻度；模式可切换并切回
- 视觉随分析变化（读数跨时刻变化）
- V3 叠合区、参考轨道口径、一键正交视图（音高正交 → 节奏正交 → 透视）
- 30 分钟稳定性：崩溃 0、ANR 0、进程全程存活（1810 秒／119 采样），PSS 稳态平坦
- 包内确含当前源码（dex 层验到 `SpatialOverlay`／`LiveCaptureCoordinator`／`MidiTakeFactory`），与《曝光暗房》无串包
- 口径诚实性：文件回放标注、未锚定摆放、射线交互、最近律音 ≠ 谱面目标、只见 dBFS

**未验证（不得写成已验收）**

- PICO 头显真机、真麦实时拾音、真实 MIDI 设备、用户对照实验、真机录屏
- 专业自动修音（`claimFixed` 仍写死 false，只有实验室夹具保守预览）
- 复调识别／自动跟谱（不在范围）

## 五、交卷材料清单

| 材料 | 路径 | 状态 |
|---|---|---|
| 说明文档 | `README.md`（含操作说明与口径） | 已有 |
| 交卷清单（本件） | `reports/submission-checklist-20261130/README.md` | 已有 |
| 演示提纲 | 应用内 `OverlayCoachSection.kt` 的 90 秒提纲（见第六节） | 已有 |
| 交卷 APK 与对账 | `reports/apk-reconcile-v3-20261127/`（aapt／dex 证据） | 已有，**待按第三节处置** |
| 装机与最小演示回归 | `reports/emulator-regression-20261128/` | 已有 |
| 30 分钟稳定性（候选包） | `stability/report-20261129-103047.md` + `samples-20261129-103047.csv` | 已有 |
| 30 分钟稳定性（历史官方） | `stability/report-20261112-085904.md`（绑 `8ba442c`） | 已有，**不可冒充新包** |
| 历史 M2 对账表 | `reports/m2-commit-apk.md` | 已有 |
| 各轮工程落盘件 | `reports/` 下 12 个目录（见 `git log`） | 已有 |

## 六、现场演示脚本（90 秒，照应用内提纲）

- 0–15 秒：用真实输入或**已标注预录**生成结构（画面必须显示「预录音 / 文件回放（不是实时采集）」）
- 15–35 秒：空间叠合（参考白线框 vs 实际实体，偏差用香槟金提示）
- 35–55 秒：选中错音构件 → 展开音分／毫秒 → 试听参考(A) 与实际(B)
- 55–75 秒：重奏并显示变化（保留前次轮廓）
- 75–90 秒：展示测试证据与项目名称

**前置动作（按序）**：① 确认模拟器上《曝光暗房》不在 Stage（先 force-stop `com.spatialcoach.sonosphere`）② 装 `com.spatialcoach.soundarchitecture` ③ 启动进 Stage。

**红线**：不要用本包装到 `com.spatialcoach.sonosphere`；不要把预录说成实时；不要把模拟器说成头显；专业模式只报 dBFS。

## 七、交卷前必做（按时间倒排）

- [ ] **2026-12-16 前**：完成第三节处置（重打 → 重跑 30 分钟稳定性 → 重做对账 → 更新本清单）
- [ ] **2026-12-18**：最终自检 + 交卷包冻结（哈希终值确认；此后只许修致命问题）
- [ ] **2026-12-19 09:00 前**：上传说明文档 + 演示脚本 + 清单 + APK
- [ ] 全程：每轮结论落 `reports/`；提交前扫密钥／账号／截图／金额；未经指令不 push

## 八、本轮自检与明确未做

- 离线复验：aapt 包名／标签／启动 Activity 与 11-27 一致；磁盘候选包 31,996,087 B / `D534B4D2…` / mtime 2026-11-27 10:32:09 与对账值逐字一致；11 项证据件路径全部存在。
- 本轮**未做**：未重打包、未装机、未跑稳定性、未改功能代码、未 push。**今日 10:30 属交易时段（09:15–11:30），档内禁止客户端交互验证，本档＝离线工程。**
- 另记：本地 `main` 与 `origin/main` 一致 —— 我的三个提交是被工程线一并推送的，**非我推送**。

## 九、下一步候选（≤3）

1. 第三节的「重打 + 重跑 30 分钟稳定性 + 重做对账」一次性做完（挑非交易窗口，12-16 前）。
2. 交卷说明文档成稿：把第四节的已验证／未验证表与第六节脚本写进面向评审的说明（README 之外另出一份）。
3. 12-18 最终自检：哈希终值确认 + 只读回归 + 交卷包冻结。
