package com.spatialcoach.soundarchitecture.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.pico.spatial.ui.design.Text
import com.spatialcoach.soundarchitecture.audio.AnalysisBus
import com.spatialcoach.soundarchitecture.audio.LiveInputKind
import com.spatialcoach.soundarchitecture.audio.MidiDeviceSource
import com.spatialcoach.soundarchitecture.audio.PracticeFragments
import com.spatialcoach.soundarchitecture.audio.PracticeVerdict
import com.spatialcoach.soundarchitecture.audio.StatusTone

/**
 * 学习者主线：五步闭环，每一步都有可按的按钮和看得见的结果。
 *
 * 引擎与分析口径沿用已有的那一套，这里只做编排和说人话。
 *
 * compact=true 时是控制台窗里的紧凑版：少几行解释，字小一点，
 * 放进舞台旁边那扇常驻的控制台窗里。
 */
@Composable
fun PracticeFlowPanel(
    compact: Boolean = false,
    referenceConfirmed: Boolean = false,
    onToggleReference: () -> Unit = {},
    onImportFirst: () -> Unit = {},
    onImportRetake: () -> Unit = {},
) {
    val context = LocalContext.current
    var step by remember { mutableStateOf(1) }
    val requestMicPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            AnalysisBus.requestStartLiveCapture(
                kind = LiveInputKind.MICROPHONE_MONO,
                permissionGranted = true,
                deviceAvailable = true,
            )
        } else {
            AnalysisBus.reportMicPermissionDenied()
        }
    }

    val demoHeard = AnalysisBus.lastDemoAlignment != null
    val firstTake = AnalysisBus.liveAlignment ?: AnalysisBus.userImports.state.first
    val retake = AnalysisBus.userImports.state.retake
    val livePair = AnalysisBus.liveComparison
    val importPair = AnalysisBus.comparison
    val recording = AnalysisBus.liveCapture.isRecording

    val currentStep = when {
        !demoHeard -> 1
        firstTake == null -> 2
        retake == null && livePair == null -> 4
        else -> 5
    }
    val shown = if (step == 0) currentStep else step

    // 录完自动往前走一步，用户不用再点一次。
    LaunchedEffect(firstTake != null, retake != null, livePair != null) {
        if (step == 2 && firstTake != null) step = 3
        if (step == 4 && (retake != null || livePair != null)) step = 5
    }

    val titleSize = if (compact) 17.sp else 20.sp
    val stepSize = if (compact) 15.sp else 17.sp
    val bodySize = if (compact) 12.sp else 13.sp
    val actionSize = if (compact) 14.sp else 16.sp
    val gap = if (compact) 4.dp else 8.dp

    Text("学音乐的人这样用", color = WindowTheme.Champagne, fontSize = titleSize)
    Spacer(Modifier.height(gap))
    StepBar(shown, compact)
    Spacer(Modifier.height(gap))

    when (shown) {
        1 -> {
            Text("第 1 步 · 先听一遍示范", color = WindowTheme.Amber, fontSize = stepSize)
            if (!compact) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "示范是四拍 A4–C5–G4–E4。听完再录，你才知道要跟的是哪一句。",
                    color = WindowTheme.Ink,
                    fontSize = bodySize,
                )
            }
            Spacer(Modifier.height(gap))
            FlowAction("听一遍示范", actionSize) {
                AnalysisBus.requestDemoPlay(PracticeFragments.Rendition.REFERENCE)
            }
            FlowAction("我听过了", actionSize) { step = 2 }
        }
        2 -> {
            Text("第 2 步 · 录我的一遍", color = WindowTheme.Amber, fontSize = stepSize)
            if (!compact) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "开麦或接 MIDI，房间会实时报：墙＝准不准，地板＝够不够响，屋顶＝亮不亮。",
                    color = WindowTheme.Ink,
                    fontSize = bodySize,
                )
            }
            Spacer(Modifier.height(gap))
            if (recording) {
                FlowAction("录完了，分析这一遍", actionSize) { AnalysisBus.requestStopLiveCapture() }
            } else {
                FlowAction("开麦录一遍", actionSize) {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        AnalysisBus.requestStartLiveCapture(
                            kind = LiveInputKind.MICROPHONE_MONO,
                            permissionGranted = true,
                            deviceAvailable = true,
                        )
                    } else {
                        requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
                FlowAction("接 MIDI 录一遍", actionSize) {
                    val available = MidiDeviceSource(context).availableDevices().isNotEmpty()
                    if (!available) {
                        AnalysisBus.reportLiveDeviceMissing(LiveInputKind.MIDI_EVENTS)
                    } else {
                        AnalysisBus.requestStartLiveCapture(
                            kind = LiveInputKind.MIDI_EVENTS,
                            permissionGranted = true,
                            deviceAvailable = true,
                        )
                    }
                }
                FlowAction("导入我的录音（第一遍）", actionSize) { onImportFirst() }
            }
            if (!referenceConfirmed) {
                Text(
                    "导入录音前先确认：这一遍就是练习句 A4–C5–G4–E4。",
                    color = WindowTheme.Ink,
                    fontSize = bodySize,
                )
                FlowAction("确认练习谱，点一下", actionSize) { onToggleReference() }
            } else {
                Text("练习谱已确认：这一遍按 A4–C5–G4–E4 对齐。", color = WindowTheme.Good, fontSize = bodySize)
            }
            Text(
                AnalysisBus.liveStatus,
                color = WindowTheme.colorOf(StatusTone.classify(AnalysisBus.liveStatus, live = AnalysisBus.liveCapture.state)),
                fontSize = bodySize,
            )
        }
        3 -> {
            Text("第 3 步 · 看这一遍差在哪", color = WindowTheme.Amber, fontSize = stepSize)
            Spacer(Modifier.height(gap))
            VerdictCard(AnalysisBus.liveAlignment ?: AnalysisBus.lastAlignment, compact)
            Spacer(Modifier.height(gap))
            FlowAction("再录一遍", actionSize) { step = 4 }
            FlowAction("看两遍的差别", actionSize) { step = 5 }
        }
        4 -> {
            Text("第 4 步 · 再录一遍", color = WindowTheme.Amber, fontSize = stepSize)
            if (!compact) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "同一句、同一速度。第二遍录完，程序会把两遍按同一口径对齐。",
                    color = WindowTheme.Ink,
                    fontSize = bodySize,
                )
            }
            Spacer(Modifier.height(gap))
            if (recording) {
                FlowAction("录完了", actionSize) { AnalysisBus.requestStopLiveCapture() }
            } else {
                FlowAction("开麦录第二遍", actionSize) {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        AnalysisBus.requestStartLiveCapture(
                            kind = LiveInputKind.MICROPHONE_MONO,
                            permissionGranted = true,
                            deviceAvailable = true,
                        )
                    } else {
                        requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
                FlowAction("导入重奏（第二遍）", actionSize) { onImportRetake() }
            }
        }
        else -> {
            Text("第 5 步 · 看两遍的差别", color = WindowTheme.Amber, fontSize = stepSize)
            if (!compact) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "只报有证据的部分：哪个音变好了、哪个音还差着。不给整体提升的大话。",
                    color = WindowTheme.Ink,
                    fontSize = bodySize,
                )
            }
            Spacer(Modifier.height(gap))
            val pair = importPair ?: livePair
            if (pair == null) {
                Text(
                    "还没有两遍可比。先录第二遍，或导入两段录音再点「比较第一遍与重奏」。",
                    color = WindowTheme.Ink,
                    fontSize = bodySize,
                )
                Spacer(Modifier.height(gap))
                FlowAction("比较第一遍与重奏", actionSize) { AnalysisBus.compareTakes() }
            } else {
                VerdictCard(pair, compact)
            }
            Spacer(Modifier.height(gap))
            FlowAction("从头再来一遍", actionSize) {
                step = 1
                AnalysisBus.requestResumeDemo()
            }
        }
    }
}

@Composable
private fun StepBar(current: Int, compact: Boolean) {
    val labels = listOf("听示范", "录我的一遍", "看差在哪", "再录一遍", "看两遍差别")
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEachIndexed { index, label ->
            val order = index + 1
            val active = order == current
            Text(
                "$order $label",
                color = if (active) Color(0xFF141A24) else WindowTheme.Ink,
                fontSize = if (compact) 11.sp else 13.sp,
                modifier = Modifier
                    .background(if (active) WindowTheme.Amber else WindowTheme.Panel)
                    .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = 4.dp),
            )
        }
    }
}

/** 结论卡：把已有数字翻成学习者能直接用的话。 */
@Composable
private fun VerdictCard(alignment: com.spatialcoach.soundarchitecture.audio.TakeAlignment?, compact: Boolean) {
    if (alignment == null) {
        Text("还没有可说的结论。先录一遍。", color = WindowTheme.Ink, fontSize = 12.sp)
        return
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(WindowTheme.Panel)
            .padding(if (compact) 8.dp else 12.dp),
    ) {
        for (line in PracticeVerdict.takeLines(alignment)) {
            Text(line, color = WindowTheme.Wireframe, fontSize = 12.sp)
            Spacer(Modifier.height(2.dp))
        }
    }
}

/** 结论卡（两遍）。 */
@Composable
private fun VerdictCard(comparison: com.spatialcoach.soundarchitecture.audio.TakeComparison, compact: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(WindowTheme.Panel)
            .padding(if (compact) 8.dp else 12.dp),
    ) {
        for (line in PracticeVerdict.comparisonLines(comparison)) {
            Text(line, color = WindowTheme.Wireframe, fontSize = 12.sp)
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun FlowAction(label: String, size: androidx.compose.ui.unit.TextUnit, onClick: () -> Unit) {
    Text(
        label,
        color = WindowTheme.Amber,
        fontSize = size,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    )
}
