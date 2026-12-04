package com.spatialcoach.soundarchitecture.stage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import android.os.SystemClock
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialPointerEvent
import com.pico.spatial.ui.foundation.dsl.registerSystem
import com.pico.spatial.ui.foundation.dsl.unregisterSystem
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.spatialcoach.soundarchitecture.audio.AnalysisBus
import com.spatialcoach.soundarchitecture.audio.AppPhase
import com.spatialcoach.soundarchitecture.audio.CorrectionClipPlayer
import com.spatialcoach.soundarchitecture.audio.EvaluationPolicy
import com.spatialcoach.soundarchitecture.audio.FileDemoPlayer
import com.spatialcoach.soundarchitecture.audio.HouseLayout
import com.spatialcoach.soundarchitecture.audio.OVERLAY_SPATIAL_NOTE
import com.spatialcoach.soundarchitecture.audio.SpatialClipPlayer
import com.spatialcoach.soundarchitecture.audio.LiveCaptureRequest
import com.spatialcoach.soundarchitecture.audio.LiveCaptureResult
import com.spatialcoach.soundarchitecture.audio.LiveInputKind
import com.spatialcoach.soundarchitecture.audio.MidiDeviceSource
import com.spatialcoach.soundarchitecture.audio.MidiTakeFactory
import com.spatialcoach.soundarchitecture.audio.MicrophoneTakeFactory
import com.spatialcoach.soundarchitecture.audio.MonoMicrophoneCapture
import com.spatialcoach.soundarchitecture.audio.OverlayAuditionSide
import com.spatialcoach.soundarchitecture.audio.PracticeSessionPlayer
import com.spatialcoach.soundarchitecture.audio.PracticeSessionRequest
import com.spatialcoach.soundarchitecture.audio.SpatialOverlay
import com.spatialcoach.soundarchitecture.audio.StageInteraction
import com.spatialcoach.soundarchitecture.audio.StageMapping
import com.spatialcoach.soundarchitecture.audio.ViewMode
import com.spatialcoach.soundarchitecture.platform.RunLog
import com.spatialcoach.soundarchitecture.ui.ModeToggle
import com.spatialcoach.soundarchitecture.ui.WindowTheme
import com.spatialcoach.soundarchitecture.ui.WorkspaceWindows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

@Composable
fun StageContent() {
    val context = LocalContext.current
    val navigator = LocalSpatialNavigator.current
    var ready by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var openAnalysis by remember { mutableStateOf(false) }
    val player = remember {
        FileDemoPlayer(context) { frame ->
            AnalysisBus.publish(frame)
        }
    }
    val practicePlayer = remember {
        PracticeSessionPlayer(context) { frame ->
            AnalysisBus.publish(frame)
        }
    }
    val correctionPlayer = remember {
        CorrectionClipPlayer(context) { frame ->
            AnalysisBus.publish(frame)
        }
    }
    val spatialPlayer = remember {
        SpatialClipPlayer { frame ->
            AnalysisBus.publish(frame)
        }
    }
    val micCapture = remember {
        MonoMicrophoneCapture(
            onFrame = { frame -> AnalysisBus.publish(frame) },
            onAutoStop = { AnalysisBus.requestStopLiveCapture() },
        )
    }
    val midiCapture = remember {
        MidiDeviceSource(
            context = context,
            onAutoStop = { AnalysisBus.requestStopLiveCapture() },
        )
    }
    val bootMs = remember { SystemClock.elapsedRealtime() }
    var field by remember { mutableStateOf<SoundField?>(null) }
    val seenPick = remember { arrayOfNulls<HouseLayout.Storey>(1) }

    LaunchedEffect(Unit) {
        RunLog.line("空间会话就绪", "stage=${WorkspaceWindows.STAGE}")
        delay(32)
        val built = try {
            // 注意：PICO Spatial 的 ECS 调用必须在 Android 主线程上做，不能挪到后台线程。
            // 贴图上传会阻塞调用线程，所以全场只上传一张白贴图（见 SolidTextures），
            // 颜色走材质基色；否则上百次上传会把主线程堵过 5 秒输入超时，冷启动被判 ANR。
            SoundField().also { it.mountOverlay() }
        } catch (thrown: Throwable) {
            RunLog.line("异常", "场景 ${thrown.javaClass.simpleName} ${thrown.message}")
            error = thrown.message ?: "房子没有搭起来"
            return@LaunchedEffect
        }
        field = built
        RunLog.line("场景构建完成", "bands=${SoundField.BANDS}")
        launch {
            runCatching { navigator.openWindowContainer(WorkspaceWindows.CUE) }
                .onFailure { RunLog.line("异常", "提示窗 ${it.javaClass.simpleName} ${it.message}") }
        }
        runCatching { player.ensureDemoFile() }
            .onSuccess {
                ready = true
                player.start()
                AnalysisBus.markPlaying(true)
                RunLog.line("关卡开始", "回放")
            }
            .onFailure {
                error = it.message ?: "演示音轨装载失败"
                AnalysisBus.errorMessage = error
                RunLog.line("异常", "音轨 ${it.javaClass.simpleName} ${it.message}")
            }
    }

    LaunchedEffect(StageCue.picked) {
        val now = StageCue.picked
        val was = seenPick[0]
        if (now != null) RunLog.line("关卡开始", now.name)
        else if (was != null) RunLog.line("关卡结束", was.name)
        seenPick[0] = now
    }

    val practiceRequest = AnalysisBus.practiceRequest
    LaunchedEffect(practiceRequest?.id) {
        val request = practiceRequest ?: return@LaunchedEffect
        when (request.action) {
            PracticeSessionRequest.Action.PLAY -> {
                val rendition = request.rendition ?: return@LaunchedEffect
                spatialPlayer.stop()
                correctionPlayer.stop()
                player.stop()
                AnalysisBus.markPlaying(true)
                val frames = withContext(Dispatchers.IO) {
                    practicePlayer.play(rendition)
                }
                if (frames == null) {
                    AnalysisBus.onPracticeCancelled()
                } else {
                    AnalysisBus.completeDemo(frames, rendition)
                }
            }
            PracticeSessionRequest.Action.RESUME_DEMO -> {
                spatialPlayer.stop()
                correctionPlayer.stop()
                practicePlayer.stop()
                player.start()
                AnalysisBus.markPlaying(true)
            }
        }
    }

    val correctionListen = AnalysisBus.correctionListenRequest
    LaunchedEffect(correctionListen?.id) {
        val request = correctionListen ?: return@LaunchedEffect
        spatialPlayer.stop()
        practicePlayer.stop()
        player.stop()
        AnalysisBus.markPlaying(true)
        val completed = withContext(Dispatchers.IO) {
            correctionPlayer.play(request.clip)
        }
        if (completed) {
            AnalysisBus.onCorrectionListenFinished()
        } else {
            AnalysisBus.onCorrectionListenCancelled()
        }
    }

    val overlayListen = AnalysisBus.overlayAuditionRequest
    LaunchedEffect(overlayListen?.id) {
        val request = overlayListen ?: return@LaunchedEffect
        correctionPlayer.stop()
        practicePlayer.stop()
        player.stop()
        spatialPlayer.stop()
        val entityName = request.targetEntityName
        val entity = entityName?.let { field?.overlayEntity(it) }
        if (entity == null) {
            AnalysisBus.onOverlayAuditionBindFailed(
                "找不到构件 ${entityName ?: "（未指定）"}，未开播。未改用非空间播放器。$OVERLAY_SPATIAL_NOTE",
            )
            return@LaunchedEffect
        }
        val bindError = spatialPlayer.prepare(request.clip, entity)
        if (bindError != null) {
            AnalysisBus.onOverlayAuditionBindFailed(bindError)
            return@LaunchedEffect
        }
        AnalysisBus.markPlaying(true)
        val requestId = request.id
        val completed = withContext(Dispatchers.IO) {
            spatialPlayer.stream()
        }
        if (AnalysisBus.overlayAuditionRequest?.id != requestId) return@LaunchedEffect
        if (completed) {
            AnalysisBus.onOverlayAuditionFinished()
        } else {
            AnalysisBus.onOverlayAuditionCancelled()
        }
    }

    val fanListen = AnalysisBus.fanBandListenRequest
    LaunchedEffect(fanListen?.id) {
        val request = fanListen ?: return@LaunchedEffect
        correctionPlayer.stop()
        practicePlayer.stop()
        player.stop()
        spatialPlayer.stop()
        val entity = field?.fanEntity(request.bandIndex)
        if (entity == null) {
            AnalysisBus.onFanBandListenBindFailed(
                "找不到 ${request.entityName}，未开播。未改用非空间播放器。空间音频未头显验收。",
            )
            return@LaunchedEffect
        }
        val bindError = spatialPlayer.prepare(request.clip, entity)
        if (bindError != null) {
            AnalysisBus.onFanBandListenBindFailed(bindError)
            return@LaunchedEffect
        }
        AnalysisBus.markPlaying(true)
        val requestId = request.id
        val completed = withContext(Dispatchers.IO) {
            spatialPlayer.stream()
        }
        if (AnalysisBus.fanBandListenRequest?.id != requestId) return@LaunchedEffect
        if (completed) {
            AnalysisBus.onFanBandListenFinished()
        } else {
            AnalysisBus.onFanBandListenCancelled()
        }
    }

    val liveRequest = AnalysisBus.liveCaptureRequest
    LaunchedEffect(liveRequest?.id) {
        val request = liveRequest ?: return@LaunchedEffect
        when (request.action) {
            LiveCaptureRequest.Action.START -> {
                spatialPlayer.stop()
                correctionPlayer.stop()
                practicePlayer.stop()
                player.stop()
                AnalysisBus.markPlaying(false)
                val error = withContext(Dispatchers.IO) {
                    when (request.kind) {
                        LiveInputKind.MICROPHONE_MONO -> micCapture.start()
                        LiveInputKind.MIDI_EVENTS -> midiCapture.start()
                        null -> EvaluationPolicy.DEVICE_MISSING
                    }
                }
                if (error != null) {
                    AnalysisBus.onLiveCaptureFailed(error)
                } else {
                    AnalysisBus.onLiveCaptureStarted()
                }
            }
            LiveCaptureRequest.Action.STOP -> {
                val kind = request.kind
                val confirmed = AnalysisBus.userImports.state.referenceConfirmed
                val result = withContext(Dispatchers.IO) {
                    when (kind) {
                        LiveInputKind.MICROPHONE_MONO -> {
                            val recording = micCapture.stop()
                            if (recording == null) {
                                LiveCaptureResult.Failed(EvaluationPolicy.MIC_NO_AUDIO)
                            } else {
                                MicrophoneTakeFactory.fromPcm(
                                    samples = recording.samples,
                                    sampleRate = recording.sampleRate,
                                    takeId = AnalysisBus.nextLiveTakeId("mic"),
                                    sourceName = "android-audiorecord",
                                    referenceConfirmed = confirmed,
                                )
                            }
                        }
                        LiveInputKind.MIDI_EVENTS -> {
                            val (messages, endMs) = midiCapture.stop()
                            MidiTakeFactory.fromMessages(
                                messages = messages,
                                takeId = AnalysisBus.nextLiveTakeId("midi"),
                                sourceName = "android-midi",
                                referenceConfirmed = confirmed,
                                sessionEndMs = endMs,
                            )
                        }
                        null -> LiveCaptureResult.Failed(EvaluationPolicy.CAPTURE_CANCELLED)
                    }
                }
                AnalysisBus.completeLiveCapture(result)
            }
        }
    }

    // 分析窗不自动铺开，否则舞台被仪表挡住。需要时再错开打开。
    LaunchedEffect(openAnalysis) {
        if (!openAnalysis) return@LaunchedEffect
        for (id in WorkspaceWindows.AUX) {
            runCatching { navigator.openWindowContainer(id) }
            delay(700)
        }
    }

    // 选了身份就把他那条线需要的窗打开：练习线开教练窗，专业线再开频谱与动态窗。
    LaunchedEffect(AnalysisBus.phase) {
        when (AnalysisBus.phase) {
            AppPhase.WELCOME -> Unit
            AppPhase.PRACTICE -> {
                runCatching { navigator.openWindowContainer(WorkspaceWindows.COACH) }
                    .onFailure { RunLog.line("异常", "教练窗 ${it.javaClass.simpleName} ${it.message}") }
            }
            AppPhase.PROFESSIONAL -> {
                runCatching { navigator.openWindowContainer(WorkspaceWindows.COACH) }
                delay(700)
                runCatching { navigator.openWindowContainer(WorkspaceWindows.SPECTRUM) }
                delay(700)
                runCatching { navigator.openWindowContainer(WorkspaceWindows.DYNAMICS) }
            }
        }
    }

    // 控制台窗点了「打开频谱窗与动态窗」。
    LaunchedEffect(AnalysisBus.openAnalysisRequest) {
        if (AnalysisBus.openAnalysisRequest <= 0) return@LaunchedEffect
        runCatching { navigator.openWindowContainer(WorkspaceWindows.SPECTRUM) }
        delay(700)
        runCatching { navigator.openWindowContainer(WorkspaceWindows.DYNAMICS) }
    }

    DisposableEffect(field) {
        val scene = field
        if (scene != null) {
            SoundFieldRuntime.install(SoundFieldRuntime(scene))
            registerSystem<SoundFieldSystem>()
        }
        onDispose {
            unregisterSystem<SoundFieldSystem>()
            SoundFieldRuntime.uninstall()
            spatialPlayer.stop()
            correctionPlayer.stop()
            practicePlayer.stop()
            player.stop()
            micCapture.stopAndDiscard()
            midiCapture.stopAndDiscard()
            AnalysisBus.markPlaying(false)
            if (scene != null) RunLog.line("关卡结束", "回放")
        }
    }

    var coverAlpha by remember { mutableStateOf(1f) }
    var showCover by remember { mutableStateOf(true) }
    LaunchedEffect(ready, error) {
        if (ready && error == null) {
            val steps = 6
            repeat(steps) { step ->
                delay(50)
                coverAlpha = 1f - (step + 1) / steps.toFloat()
            }
            showCover = false
            RunLog.line("首帧渲染完成", "ms=${SystemClock.elapsedRealtime() - bootMs}")
        } else {
            coverAlpha = 1f
            showCover = true
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B0E14))) {
        val scene = field
        if (ready && scene != null) {
            SpatialView(
                Modifier
                    .fillMaxSize()
                    .pointerInput(scene) {
                        detectSpatialPointerEvent(
                            context,
                            TargetEntity.any { entity ->
                                val name = entity.getName() ?: return@any false
                                StageMapping.isFanEntity(name) ||
                                    StageMapping.isRulerEntity(name) ||
                                    StageMapping.isOverlayEntity(name) ||
                                    name.startsWith("SaPick_")
                            },
                        ) { infos ->
                            val hit = infos.lastOrNull { it.targetedEntity != null } ?: infos.lastOrNull()
                            if (hit == null) {
                                if (infos.any { it.isUpEvent() }) AnalysisBus.clearFollow()
                                return@detectSpatialPointerEvent false
                            }
                            val name = hit.targetedEntity?.getName()
                            if (name.isNullOrEmpty()) {
                                if (hit.isUpEvent() || !hit.pressed) AnalysisBus.clearFollow()
                                return@detectSpatialPointerEvent false
                            }
                            if (name.startsWith("SaPick_") && hit.isUpEvent()) {
                                val storey = when (name.removePrefix("SaPick_")) {
                                    "FOUNDATION" -> HouseLayout.Storey.FOUNDATION
                                    "WALL" -> HouseLayout.Storey.WALL
                                    "ROOF" -> HouseLayout.Storey.ROOF
                                    else -> null
                                }
                                if (storey != null) {
                                    scene.picked = if (scene.picked == storey) null else storey
                                }
                                return@detectSpatialPointerEvent true
                            }
                            val pressed = hit.pressed && !hit.isUpEvent()
                            val result = StageInteraction.onHit(
                                entityName = name,
                                x = hit.x,
                                y = hit.y,
                                pressed = pressed,
                                frame = AnalysisBus.frame,
                                overlay = AnalysisBus.overlayScene,
                            )
                            if (result == null) {
                                if (!pressed) AnalysisBus.clearFollow()
                                return@detectSpatialPointerEvent false
                            }
                            AnalysisBus.updateProbe(result.first, result.second)
                            true
                        }
                    },
            ) { content, _ ->
                content.addEntity(scene.root)
                content.addEntity(scene.floorEntity)
            }
        }
        if (AnalysisBus.phase == AppPhase.PRACTICE) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                PurposeCard(Modifier.padding(16.dp))
            }
        }
        if (showCover) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = coverAlpha }
                    .background(Color(0xFF0B0E14)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    error ?: "声之建筑正在搭好",
                    color = Color.White,
                    fontSize = 48.sp,
                    modifier = Modifier.padding(28.dp),
                )
            }
        }
    }
}

@Composable
private fun PurposeCard(modifier: Modifier = Modifier) {
    val frame = AnalysisBus.frame
    val hz = frame.pitchHz
    val where = when {
        hz == null || hz < 40.0 -> "听着。哪一层在动，这一声就在哪一层。"
        hz < HouseLayout.FOUNDATION_MID_HZ -> "这一声偏低，落在地板上。地板会鼓起来。"
        hz < HouseLayout.ROOF_MID_HZ -> "这一声在中间，落在墙上。墙会鼓起来。"
        else -> "这一声偏高，落在屋顶上。屋顶会鼓起来。"
    }
    val cents = frame.cents
    val aim = when {
        cents == null -> "中间的绿点是音准。偏高往右，偏低往左。"
        cents > 20.0 -> "现在偏高，绿点在右边。声音放低一点，它回到中间。"
        cents < -20.0 -> "现在偏低，绿点在左边。声音抬高一点，它回到中间。"
        else -> "绿点靠近中间，这一声是稳的。"
    }
    Column(
        modifier
            .background(Color(0xF0141A24))
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text("看这一声落在房子的哪一层", color = WindowTheme.Champagne, fontSize = 20.sp)
        Text(where, color = Color.White, fontSize = 16.sp, modifier = Modifier.padding(top = 4.dp))
        Text(aim, color = WindowTheme.AmberDim, fontSize = 15.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun StageHud(modifier: Modifier = Modifier, onOpenAnalysis: () -> Unit) {
    val mode = AnalysisBus.mode
    val frame = AnalysisBus.frame
    val playing = AnalysisBus.playing
    val selected = AnalysisBus.overlayScene.selected
    Column(
        modifier
            .padding(16.dp)
            .background(Color(0xE60B0E14))
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text("声之建筑", color = WindowTheme.Champagne, fontSize = 22.sp)
        Text(
            "低频是地，中频是墙，高频是顶。",
            color = Color.White,
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (selected != null) {
            val readout = SpatialOverlay.selectionReadout(AnalysisBus.overlayScene)
            if (readout != null) {
                Text(readout, color = WindowTheme.CyanGlass, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
            }
        } else {
            val cents = frame.cents
            val pitchHz = frame.pitchHz
            val liveReadout = if (mode == ViewMode.PROFESSIONAL && frame.noteName != null && pitchHz != null && cents != null) {
                "${frame.noteName}  ${"%.1f".format(pitchHz)} Hz  ${"%.0f".format(cents)} 音分"
            } else {
                AnalysisBus.practiceCue.sentence
            }
            Text(liveReadout, color = WindowTheme.AmberDim, fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp))
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            ModeToggle(color = WindowTheme.Champagne)
        }
        Text(
            "一键正交视图 · ${SpatialOverlay.viewLabel(AnalysisBus.overlayScene.view)}",
            color = WindowTheme.CyanGlass,
            fontSize = 14.sp,
            modifier = Modifier
                .padding(top = 8.dp)
                .clickable { AnalysisBus.cycleOverlayView() }
                .padding(vertical = 4.dp),
        )
        if (selected != null) {
            Text(
                "试听参考（A）",
                color = WindowTheme.Champagne,
                fontSize = 14.sp,
                modifier = Modifier
                    .clickable { AnalysisBus.requestOverlayAudition(OverlayAuditionSide.REFERENCE) }
                    .padding(vertical = 4.dp),
            )
            Text(
                "试听实际（B）",
                color = WindowTheme.Champagne,
                fontSize = 14.sp,
                modifier = Modifier
                    .clickable { AnalysisBus.requestOverlayAudition(OverlayAuditionSide.PERFORMANCE) }
                    .padding(vertical = 4.dp),
            )
        }
        Text(
            if (playing) "正在回放这一句" else "已暂停",
            color = WindowTheme.Ink,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text(
            "打开分析窗",
            color = WindowTheme.CyanGlass,
            fontSize = 15.sp,
            modifier = Modifier
                .padding(top = 6.dp)
                .clickable(onClick = onOpenAnalysis)
                .padding(vertical = 4.dp),
        )
    }
}

