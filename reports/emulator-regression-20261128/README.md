# 候选包装机与最小演示回归（模拟器 emulator-5554）· 2026-11-28 Asia/Shanghai

工程目录：`G:\minimaxworkspace\pico-sonosphere`（公开仓库 `pico-voice`，分支 `main`）。本轮开始时 HEAD = `869bcb5`，其父 `11c3abf`（候选包的 SourceCommit）。

## 一、本轮唯一待办项

**把 11-27 打包的交卷候选包装到模拟器上，做最小演示回归。**

- 优先级＝交卷阻塞项：候选包此前**只有离线证据**（aapt 包名、dex 类名、101 例单测），**从未在设备上跑过**；交卷前必须有真机（此处为模拟器）证据，否则「能演示」只是纸面说法。
- 窗口条件：2026-11-28 是**周六、A 股休市**，没有交易时段占用，正是昨天排第一位的「非交易时段窗口」。本轮**未触碰同花顺客户端、未改 moneyBot 任何文件与 cron**。
- 里程碑 gate：2026-11-28 ≤ 2026-12-05，功能面冻结期。**本轮不改任何功能代码**，只装机、只取证。

## 二、装机前状态（实读）

| 项 | 值 |
|---|---|
| 设备 | `emulator-5554`（product:swan / pico_spaceos_emulator_x86_64），设备时钟 Sat Nov 28 10:31 CST，与本机一致；uptime 2 天 22 小时，load 0.28 |
| 本包是否已装 | **未安装**（`pm list` 当时只有 `com.spatialcoach.exposureterrain` 与 `com.spatialcoach.sonosphere`） |
| 暗房状态 | `com.spatialcoach.sonosphere` 在跑，但 **ELAPSED 2-22:26:27 ⇒ 是 2 天 22 小时前的遗留进程**，不是正在进行的演示 |
| 处置 | 按 README 既有流程 force-stop 暗房（**未清用户数据、未杀 qemu/emulator**），与 2026-11-17 轮同一处置。暗房仍处于已安装状态 |

## 三、装机与启动（实读）

| 项 | 值 |
|---|---|
| 装机命令 | `pico-cli app install <apk> -r` ⇒ **Success**，退出码 0（`logs/pico-cli-install.log`） |
| 设备侧安装核实 | codePath `/data/app/~~hExrL6PXBqp8E-xEFZ2y8w==/com.spatialcoach.soundarchitecture-mCJdy50qgRFtCd3LQCLwig==`；versionName 1.0；firstInstallTime = lastUpdateTime = **2026-11-28 10:31:28** |
| 装入的包 | 磁盘 `app-debug.apk`，31,996,087 B，SHA256 `D534B4D2…684C949`（与 11-27 对账值逐字一致 ⇒ 期间无人改动包） |
| 启动 | `pico-cli app launch` ⇒ Stage 容器 id=15、name=**SOUNDARCHITECTURE**、stageStyle=1、immersion=50、upperLimbRenderMode=1；进程 pid 5940 |
| 副窗注册 | 10:31:44.395–396 依次 `registerWindowContainer: SA_SpectrumWindow` / `SA_DynamicsWindow` / `SA_CoachWindow`（`logs/app-window-and-overlay-events.txt`） |

## 四、逐项结果（模拟器 · 文件回放）

| 验收项 | 结果 | 证据 |
|---|---|---|
| V-03 专业模式同时可见音高、频谱、动态 | **通过** | `ui/spectrum.xml`、`ui/dynamics.xml`、`ui/coach.xml` |
| V-04 练习模式见音准方向、起音/节奏、强弱与一句人话 | **通过** | `ui/pm-spectrum.xml`、`ui/pm-dynamics.xml`、`ui/pm-coach.xml` |
| 模式可切换，且切回专业后刻度仍在 | **通过** | `ui/probe-m1.xml`（专业）→ `probe-m2.xml`（练习）→ `probe-m3.xml`（再切回前）→ `probe-m4.xml`（切回后） |
| 三扇副窗 | **通过** | 三窗 uiautomator 均有真实读数 |
| 视觉随分析变化 | **通过** | 同一进程内读数跨时刻变化：最近律音 A#4 +42 音分 → A4 0 音分 → A4 +34 音分；强弱「力度适中」→「偏强」；峰值约 322 → 387 → 430 Hz |
| 输入为文件回放/合成，未写成 V-10 | **通过** | 界面原文「文件回放（合成音轨）。模拟器无真麦；实时拾音需另开头显验收。」 |
| 未校准幅度未写 dB SPL | **通过** | 仅见 dBFS（`动态`窗 `RMS -10.0 dBFS`） |
| **V3 叠合增量在设备上真实存在** | **通过** | 练习窗出现「空间叠合」区与参考轨道口径；logcat 10:32:37–38 创建叠合实体 `SaOverlaySlotStem_16`、`SaOverlaySlotSolid_17` |
| **V3 一键正交视图可切换** | **通过** | 音高正交（侧视时间×音高）→ 节奏正交（俯视时间轴）→ 透视（默认桌面摆放），逐次点击可复现（`ui/view-1..3.xml`） |
| 致命错误 | **未见** | 全程 logcat 无 `FATAL EXCEPTION` / `ANR in` / 进程死亡 |
| 30 分钟稳定性 | **未跑** | 本轮不跑，不继承 `8ba442c` 的通过结论 |

## 五、界面文本（原文摘录）

专业模式（`ui/spectrum.xml` / `ui/dynamics.xml` / `ui/coach.xml`）：

- 频谱窗：`频谱`｜`峰值约 322 Hz    分辨 21.5 Hz/格`｜`刻度：125 · 250 · 500 · 1k · 2k · 4k Hz`｜`专业模式修音证据：尚未生成预览。频谱仍显示当前回放。`
- 动态窗：`动态`｜`RMS -10.0 dBFS    峰值 0.450`｜`刻度：-48  -24  -12  -6  0 dBFS`
- 练习提示窗：`练习提示（专业模式也可对照）`｜`最近律音 A4    448.7 Hz    +34 音分（不是谱面目标）`｜`起音间隔 比较稳`｜`强弱 力度适中`｜`对着 A4，再低一点。`｜`切换到练习模式`

练习模式（`ui/pm-*.xml`）：**专业刻度全部收起**——频谱窗只剩 `练习模式：这里只提示声音主要在哪一带。`；动态窗标题变 `强弱`、只剩 `偏强`（无 dBFS 刻度）；练习窗标题变 `练习提示`（去掉「专业模式也可对照」）、不再显示 Hz/音分行。

## 六、口径诚实性核对（原文可见）

- `最近律音 A4 … +34 音分（不是谱面目标）` ⇒ 最近律音与谱面目标分开标注 ✔
- `默认桌面尺度约 1.2 米宽，位置是未锚定的默认摆放，禁止遮挡真实琴键。尚未完成对实体乐器的真机锚定。` ✔
- `交互默认使用控制器射线。手势跟随仅作加分项，尚未通过稳定性测试，不能写成已验收。` ✔
- `预录音 / 文件回放（不是实时采集）` ✔
- `已切换到音高正交（侧视时间×音高）。这是轨道根节点的正交摆放，不是已验证的真机锚定。` ✔

## 七、明确未做（不得据此推断）

- **未做头显验收、未做真机、未接真麦、未接真实 MIDI 设备、未录屏、未跑 30 分钟稳定性。** 本轮证据只说明「模拟器上文件回放可跑通」，**不能写成「已在头显上验证的实时拾音」**，也不能声称完成 W4。
- **客户端截图未入库**：按公开仓库约束，截图只存本机临时目录（路径不入库；`stage-01.png` 为空房间视角、`stage-final.png` 为含三窗与扇面的空间合成），仓库内一律只有文本证据（uiautomator XML + 过滤 logcat）。
- 未 push（未经 hommi 明确指令）。

## 八、操作要点（供下一轮直接用）

- 副窗是空间 3D 里的窗，**uiautomator 的 bounds 属于该窗自身曲面**（教练窗 1440×1040、舞台 2160×1440），屏幕合成图是 2160×2158 ⇒ **直接 `input tap <x> <y>` 会打空**。
- 有效做法：把舞台带到前台用 `adb shell input tap 1027 1299 --layerid 252`，再从舞台窗的 uiautomator XML 取按钮 bounds，**用同一 `--layerid 252` 在该坐标系内点击**。11-17 轮记的 `layerid 252` 至今仍有效。
- 副窗内容可单独取：`am start -n com.spatialcoach.soundarchitecture/.platform.<XxxWindowActivity>` 把该窗带到前台，再 `uiautomator dump` + `adb pull`。

## 九、遗留与下一步候选

- 设备当前状态：声之建筑在跑（专业模式 ＋ 透视默认视图），暗房遗留进程已被停止但仍安装着，其属主可自行重启。
- 下一步候选（≤3）：
  1. **30 分钟稳定性**：按 `tools/stability-30min.ps1` 在模拟器上跑一轮并单独对账（需独占设备窗口）。
  2. **交卷清单对齐（12-12 前）**：把 APK 哈希、包名、Stage id、演示脚本、已验证／未验证清单逐项对齐成交卷用清单。
  3. **头显验收**：真机不可得时，至少把「模拟器已验证 / 头显未验证」在交卷文档里写死，避免被误读成已验收。
