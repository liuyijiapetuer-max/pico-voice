# Unity 参赛包 · 30 分钟稳定性验收清单

日期：2026-12-04　　适用对象：`com.spatialcoach.soundarchitecture.unity`（Unity OpenXR 参赛包）　　门槛依据：官方准入门槛第 3 条「连续运行 30 分钟无崩溃、卡死、数据丢失」

---

## 一、为什么要有这一份

**结论：Android 侧那次 30 分钟不能顶替参赛面的证据，门槛是对参赛包本身说的；而且 Unity 包多一条 adb 判不出来的失败模式，必须有人在场。**

| 项 | Android 侧已有 | Unity 参赛面 |
| --- | --- | --- |
| 包身份 | 有：31,996,087 B／SHA256 `D534B4B2…684C949`／`11c3abf` | 无：本机构不出参赛包 |
| 30 分钟稳定性 | 有：崩溃 0、ANR 0、进程全程存活（1810 秒／119 采样） | 无 |
| 判定脚本 | `tools/stability-30min.ps1` | **同一个脚本可用**，它是 adb 口径，与应用是不是 Android 原生无关 |

⇒ 门槛第 3 条要求的「等价 30 分钟证据」，在 Unity 包构建出来之后，用同一个脚本跑一轮即可；本清单把命令、判据和 XR 特有的那条差别写死。

---

## 二、前置条件

| 序号 | 条件 | 怎么确认 |
| --- | --- | --- |
| 1 | 参赛包已构建 | Unity 菜单「声之建筑/打 Android APK」产出 `Build/soundroom.apk` |
| 2 | 包身份已记录 | `reports/unity-contest-package-identity.md` 有字节数与 SHA256 |
| 3 | 设备在线 | `adb devices -l` 能看到目标设备（PICO 真机优先；模拟器可作预跑，不能作最终证据） |
| 4 | 有人在场 | 见第五节：XR 渲染卡死进程还活着，adb 判不出来 |

---

## 三、一条命令

**结论：判据已经在脚本里，不要另写脚本；只差把包名、APK 路径和 Unity 的日志 tag 换掉。**

```powershell
# 在仓库根目录执行
pwsh -NoProfile -ExecutionPolicy Bypass -File tools\stability-30min.ps1 `
  -Minutes 30 `
  -Package com.spatialcoach.soundarchitecture.unity `
  -Apk "G:\minimaxworkspace\pico-sonosphere\UnitySoundRoom\Build\soundroom.apk" `
  -LogTags 'Unity:V','AndroidRuntime:E','ActivityManager:I' `
  -SourceCommit "<构建该包的 commit>" `
  -OutDir "G:\minimaxworkspace\pico-sonosphere\reports\unity-stability-<日期>"
```

要点：

| 项 | 说明 |
| --- | --- |
| `-Package` | 参赛包名是 `com.spatialcoach.soundarchitecture.unity`，与 Android 侧的 `com.spatialcoach.soundarchitecture` 不同，**别填错** |
| `-LogTags` | Unity 用 `Debug.Log` 输出，logcat 里 tag 是 `Unity`，不是 `SoundArchitecture`；不覆盖就会收不到应用自己的日志 |
| `-SourceCommit` | 填**构建那个包的 commit**，不是事后对账文档的 commit |
| `-OutDir` | 产出落在仓库外或 `reports/` 下；APK 本身不入库 |

---

## 四、判据

**结论：脚本自动判前三类；第四类「渲染卡死」脚本判不了，必须人证。**

| 判据 | 谁判 | 通过口径 |
| --- | --- | --- |
| 崩溃 | 脚本 | crash buffer 无 `FATAL EXCEPTION`，进程全程存活 |
| 卡死（系统级） | 脚本 | 本轮无本应用的 `am_anr` |
| 数据丢失 | 脚本 | 进程未重启、PID 全程不变，采样表 `pid_alive` 全真 |
| 内存增长 | 脚本 | PSS 稳态平坦，不单调上涨（上涨即有界缓冲嫌疑） |
| **画面仍在刷新、交互仍有响应** | **人** | 见第五节 |

---

## 五、XR 特有的那条：进程活着不等于画面活着

**结论：Unity 包在 OpenXR 里如果渲染线程卡住，进程照样活着、PSS 照样平稳，adb 三类判据全绿，但评委看到的是一张静止的画面——这条脚本判不出来，必须有人在 30 分钟里抽样动手。**

| 抽样 | 频次 | 做什么 | 留什么证据 |
| --- | --- | --- | --- |
| 交互抽样 | 每 5 分钟 | 转向一个构件、按一次扳机或回车，确认高亮与放回仍有反应 | logcat 里 `SoundArchitecture event=` 的对应行 |
| 画面抽样 | 每 10 分钟 | 截一张屏，确认画面在动、不是静止帧或黑屏 | 截图（**不入库**，客户端截图不进公开仓库） |
| 音频抽样 | 每 10 分钟 | 确认练习句还在响，残响尾巴还在 | 录屏或口述记录 |

判定口径：任一次抽样出现「按了没反应」「画面静止」「声音停了」且无法立刻恢复 ⇒ 本轮判不通过，当场记录时间点与现象。

---

## 六、产出件

| 产出 | 路径 | 入库 |
| --- | --- | --- |
| 采样 CSV | `<OutDir>/samples-<时间戳>.csv` | 是 |
| 报告 | `<OutDir>/report-<时间戳>.md` | 是 |
| 应用日志（流式落盘） | `<OutDir>/applog-<时间戳>.txt` | 是（小文件） |
| 完整 logcat | `<OutDir>/logcat-<时间戳>.txt` | **否**（体积大，`.gitignore` 已排除 `stability/logcat-*.txt`） |
| 抽样截图 | 本地留档 | **否**（客户端截图不进公开仓库） |

落档后还要回填两处：`reports/unity-contest-package-identity.md`（包身份）与交卷说明的「验证状态」表（把「30 分钟稳定性：未做」改成实际结论）。

---

## 七、这一轮明确没做

| 事项 | 原因 |
| --- | --- |
| 跑这一轮 30 分钟 | 参赛包构建不出来，本机无 Unity 6000.3.25f1 |
| PICO 真机取证 | 无参赛包可装 |
| 判定脚本的实跑验证 | 只做了参数化改动（新增 `-LogTags`），未在参赛包上实跑过；Android 侧原口径已实跑过 |

---

**状态：本清单与 `-LogTags` 参数已就绪，命令可直接执行；参赛包未构建、30 分钟未跑、无人证抽样未做；未 push。**
