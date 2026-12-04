# 参赛面切换登记与交卷材料对齐 · 2026-12-04

**一句话**：参赛面已从 Android PICO 应用切到 **Unity OpenXR 房间**（`UnitySoundRoom/`）；我此前三份交卷材料全部对着旧参赛面写，今日已统一标注降级为「Android 侧（测量参考）证据」；新参赛面目前**零交卷包身份记录、零稳定性、零头显验收**，且**本机没有 Unity 编辑器、构建不出参赛包**。

工程目录 `G:\minimaxworkspace\pico-sonosphere`（公开仓库 `pico-voice`，分支 `main`）。交卷截止 **2026-12-19 09:00（Asia/Shanghai）**。本件 as-of **2026-12-04 10:3x（Asia/Shanghai）**。

## 一、事实（全部实读）

| 项 | 值 | 出处 |
|---|---|---|
| 赛道 | **最佳沉浸内容创作**（原 Spatial） | `README.md:3`、根目录 `提交说明.md` |
| 开发模式 | Unity OpenXR，Full Space | 同上 |
| 参赛工程 | **`UnitySoundRoom/`**（基于 PICO 官方 OpenXR 模板，Unity 6000.3.25f1） | `提交说明.md`、`UnitySoundRoom/ProjectSettings/ProjectVersion.txt` |
| 参赛面内容 | 一间房间四个声部（音高／节奏／音量／音色），空间混合；编辑器按住鼠标右键转头，头显用头显朝向 | `README.md:4`、`提交说明.md` |
| Android 侧定位 | 「Kotlin `:audio-core` 是**测量参考**，不是沉浸赛道的安装包」 | `README.md:6`、`提交说明.md` |
| 根目录交卷材料 | `提交说明.md`（567 B）、`路演脚本-90秒.md`（472 B），均 2026-12-03 17:13 | 实读 |
| HEAD | `08d0589`（12-03 17:01）feat: 声之建筑可用演示与手机黑屏回退 | `git log` |
| 参赛面相关提交 | `510a4e4`（声音房子布局与缺陷墙接线）→ `cd518bd`（Unity OpenXR 切片）→ `e165e92`（接 OpenXR 模板、空间混合）→ `08d0589`（可用演示与手机黑屏回退） | `git log` |
| 工程线在途 | 工作区 `M UnitySoundRoom/Assets/SoundRoom/Scripts/SoundRoomRig.cs` 未提交；未跟踪 `.tmp-ui/` | `git status` |

## 二、新旧参赛面对照（我方证据的重新定位）

| 项 | 旧参赛面（Android） | 新参赛面（Unity） |
|---|---|---|
| 交付物 | APK `com.spatialcoach.soundarchitecture` | Unity OpenXR Full Space 工程（`ContestBuild.cs` 的「声之建筑/打 Android APK」目标为 `BuildTarget.Android` + Composition Layers） |
| 交卷包身份 | **有**：31,996,087 B／SHA256 `D534B4D2…684C949`／SourceCommit `11c3abf` | **无**：本机构不出，无字节数／哈希记录 |
| 稳定性 | **有**：模拟器跑满 30 分钟，崩溃 0、ANR 0、进程全程存活（1810 秒／119 采样） | **无** |
| 设备验收 | **有**：模拟器装机 + 最小演示回归（三扇副窗、模式切换、V3 叠合与正交视图） | **无**：头显验收未做（工程线自述「真机头动尚未复核」） |
| 说明文档 | `reports/submission-brief-20261201/`（约 7.9 KB，Android 面） | 根目录 `提交说明.md`（567 B，Unity 面） |
| 演示脚本 | `reports/submission-script-20261202/`（约 9.1 KB，Android 面） | 根目录 `路演脚本-90秒.md`（472 B，Unity 面） |
| 清单 | `reports/submission-checklist-20261130/` | 无对应件 |

## 三、我方三份材料的处置（今日已做）

`reports/submission-checklist-20261130/`、`reports/submission-brief-20261201/`、`reports/submission-script-20261202/` 三份**全部改为 Android 侧口径**：顶部追加「参赛面已切换」注记，并统一把「交卷包」措辞改为「Android 侧候选包（测量参考侧，非参赛包）」；`README.md` 的对账段与相关段落同步订正。**三份正文原字节保留，只追加注记、不改写历史。**

## 四、新参赛面的缺口（按优先级）

1. **本机没有 Unity 6000.3.25f1 编辑器 ⇒ 构建不出参赛包、也做不了包身份对账。** 实读证据：`C:\Program Files\Unity\Hub\Editor` 不存在；`E:\software\Unity` 下只有 `cli/` 与一个 **0 字节**的安装日志，ini 里 Editor 模块标 `install=true` 但无落盘目录；`E:\software\unity\cli\bin\unity.exe --version` → `1.0.0`（CLI 自身版本，**不是编辑器**）；`LOCALAPPDATA\Unity` 只有 licensing client 与配置。
   ⇒ 处置：① 在装有 Unity 6000.3.25f1 + Android Build Support 的机器上用 `声之建筑/打 Android APK` 构建；② 产物落到**仓库外**归档目录并记 SHA256（APK 不入库）；③ 回到本档补一份 Unity 包身份对账件（字节数／哈希／构建命令／SourceCommit），并把 `reports/` 里的 Android 对账件明确降级为测量参考侧。
2. **Unity 参赛包零稳定性记录**：能构建后仍需在 12-18 前跑一轮。Android 侧的 `tools/stability-30min.ps1` 是 adb 口径，**不能直接套用** ⇒ 需另立 Unity 判定（进 Stage 存活、无崩溃、音频不中断、长时间不崩）。
3. **头显验收缺位，而它正是本参赛面的命门**：工程线自设红线——「真机头动尚未复核」「听不出左右之前，不要把这条改回 Spatial 赛道」「真机上如果左右听不出来，这场不要讲头动」。**左右声是否听得出来，必须由有头显的人实听一次**；离线档无法代办。
4. **材料体量落差**：根目录两份交卷材料合计 **1,039 B**；Android 侧对应三份各约 6–9 KB。评审看到的是极简说明 —— 需要确认这是有意为之（沉浸内容赛道讲体验）还是尚未补齐。
5. **公开仓库卫生**：工作区有未跟踪的 `.tmp-ui/screen.png`（1.7 MB，**客户端截图**），**未被 `.gitignore` 排除** ⇒ 工程线若执行 `git add -A` 会把客户端截图带进公开仓库。建议由工程线把 `.tmp-ui/` 加入忽略；我方不代改他人文件。

## 五、需要知悉／拍板的事（我方无权自行决定）

- **赛道与参赛面已切换**（Spatial → 最佳沉浸内容创作；Android → Unity）。这**重置了证据链**：官方 30 分钟稳定性、装机回归、APK 对账全部不再对应参赛包；新参赛面需要重建证据。
- **本档（cron）的身份描述已过期**：仍写「PICO Space Program 2026 **Spatial** 赛道独立参赛应用」「包名必须是 `com.spatialcoach.soundarchitecture`」。档内禁止新建／改绑 cron ⇒ 是否更新档的身份描述，请由总控或 hommi 决定。
- **构建前置**：本机无 Unity 编辑器。若交卷包必须在本机产出，需先装 Editor 6000.3.25f1（模块清单约 4.0 GB）+ Android Build Support（约 1.5 GB）；否则需指定一台已有 Unity 的机器。

**官方规则侧的连带影响**（引自我方 11-06／11-07 的官方规则档案，as-of 2026-11-06／07，**需对最新官方规则复核**）

- **奖金档位随之改变**：我方记录的奖金结构为「最佳PICO Spatial ¥60,000×2 / 最佳Unity ¥20,000×2 / **最佳沉浸 ¥20,000×2** / 优秀PICO Spatial ¥10,000×5 / 最佳创意创作者 ¥10,000×5」。参赛面从 PICO Spatial 改到最佳沉浸内容创作 ⇒ 目标奖池从最高档落到 ¥20,000×2 档（若以「最佳沉浸」参评）。
- **同一作品只能参评一次、不得跨赛道重复申领**（官方规则②）⇒ 切换赛道后**不能**再以同一内容同时投 PICO Spatial 与最佳沉浸；这次切换是二选一，不能两头占。
- **准入门槛第 3 条对新参赛面同样成立**：「连续运行 30 分钟无崩溃、卡死、数据丢失」是进入正式评分的硬门槛 ⇒ Unity 参赛包必须有**等价的 30 分钟证据**（Android 侧那次不能顶替）。
- **门槛①「可装可启可退」⇒ Unity 参赛包必须真的构建得出来、装得上**（本机无编辑器即卡在这一条）。
- **截稿 12-19 09:00 可多次更新；决赛路演 12-26（北京大钟寺 F3）** ⇒ 根目录 `提交说明.md` 服务截稿提交面，`路演脚本-90秒.md` 服务决赛路演场，两者都属「材料齐全」这一门槛。

## 六、本轮自检与明确未做

- 本轮为**离线登记**：实读 README 现行口径与结构、根目录两份交卷材料、`UnitySoundRoom/` 目录结构与 `ProjectVersion.txt`、`ContestBuild.cs` 的构建目标与菜单项、Unity 安装痕迹（Hub/Editor 目录、ini、安装日志、CLI 版本）、git 现状（HEAD／与 `11c3abf` 的代码差距／在途改动）。
- **未做**：未构建 Unity 包、未装机、未跑稳定性、未改任何功能代码、未改工程线文件（只在自己的 4 份材料里追加／订正口径）、未 push。今日 10:30 属交易时段（09:15–11:30），档内禁止客户端交互验证，本档＝离线工程。
