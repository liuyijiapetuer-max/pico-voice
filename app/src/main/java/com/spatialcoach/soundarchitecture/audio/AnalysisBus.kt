package com.spatialcoach.soundarchitecture.audio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job

/**
 * 主舞台和三扇副窗共享的一份分析状态。
 * 默认输入是文件回放。用户可手动开始麦克风或 MIDI 采集，但不能写成「已头显验证的实时拾音」。
 */
object AnalysisBus {
    const val INPUT_LABEL = "文件回放（合成音轨）"
    const val DEVICE_NOTE = "模拟器无真麦；实时拾音需另开头显验收"
    const val REVIEW_NOTE =
        "用户重奏比较只接受已确认的 practice-melody-v1 录音 WAV。内置合成示范是独立演示，不是用户成果。舞台拖动只是查看，不是修音。"

    var mode by mutableStateOf(ViewMode.PROFESSIONAL)
        private set

    /**
     * 应用阶段。启动时先停在 WELCOME，把用途说清楚再让用户选身份，
     * 不再用一句机制说明当开场。
     */
    var phase by mutableStateOf(AppPhase.WELCOME)
        private set

    var frame by mutableStateOf(AnalysisFrame.silent())
        private set

    var playing by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)

    var probe by mutableStateOf<InteractionProbe?>(null)
        private set

    var followingHand by mutableStateOf(false)
        private set

    var practiceRequest by mutableStateOf<PracticeSessionRequest?>(null)
        private set

    var demoPausedForPractice by mutableStateOf(false)
        private set

    var practiceStatus by mutableStateOf("尚未导入用户演奏")
        private set

    var takeFirst by mutableStateOf<PerformanceTake?>(null)
        private set

    var takeRetake by mutableStateOf<PerformanceTake?>(null)
        private set

    var lastAlignment by mutableStateOf<TakeAlignment?>(null)
        private set

    var lastDemoAlignment by mutableStateOf<TakeAlignment?>(null)
        private set

    var previousDemoAlignment by mutableStateOf<TakeAlignment?>(null)
        private set

    var comparison by mutableStateOf<TakeComparison?>(null)
        private set

    var correctionSession by mutableStateOf<CorrectionSession?>(null)
        private set

    var correctionOperator by mutableStateOf(CorrectionOperatorKind.BAND_ATTENUATE)
        private set

    var correctionStartMs by mutableStateOf(0L)
        private set

    var correctionEndMs by mutableStateOf(0L)
        private set

    var correctionStatus by mutableStateOf("尚未加载实验室夹具")
        private set

    var correctionListenRequest by mutableStateOf<CorrectionListenRequest?>(null)
        private set

    var overlayScene by mutableStateOf(SpatialOverlay.layout())
        private set

    var overlayView by mutableStateOf(OverlayViewKind.PERSPECTIVE)
        private set

    var overlayStatus by mutableStateOf(
        "参考轨道已按 A4–C5–G4–E4 摆出白线框。${EvaluationPolicy.PRERECORDED_BANNER}。${EvaluationPolicy.UNANCHORED_PLACEMENT}",
    )
        private set

    var overlayAuditionRequest by mutableStateOf<OverlayAuditionRequest?>(null)
        private set

    var fanBandListenRequest by mutableStateOf<FanBandListenRequest?>(null)
        private set

    var fanBandListenStatus by mutableStateOf("")
        private set

    var defectWallStatus by mutableStateOf(HouseLayout.DEFECT_EMPTY_STATUS)
        private set

    var approachStatus by mutableStateOf(
        "走近突出尚未读取官方头显位姿，点选仍可突出一带。空间音频未头显验收。",
    )
        private set

    var approachBandIndex by mutableStateOf<Int?>(null)
        private set

    val liveCapture = LiveCaptureCoordinator()

    var liveCaptureRequest by mutableStateOf<LiveCaptureRequest?>(null)
        private set

    var liveStatus by mutableStateOf(liveCapture.state.status)
        private set

    var liveAlignment by mutableStateOf<TakeAlignment?>(null)
        private set

    /** 叠合优先对准的那一遍。实时采集成功后必须盖过先前导入，才能试听原切片。 */
    private var overlayFocus: OverlayContentKind = OverlayContentKind.DEMO

    var previousLiveAlignment by mutableStateOf<TakeAlignment?>(null)
        private set

    /**
     * 用户导入发布的唯一状态门。所有写槽必须经过 [beginUserImport] / [publishUserImport]，
     * 与 [UserImportCoordinatorTest] 覆盖的同一套令牌规则。
     */
    val userImports = UserImportCoordinator()

    private var requestSeq = 0L
    private var correctionListenSeq = 0L
    private var overlayAuditionSeq = 0L
    private var fanBandListenSeq = 0L
    private var liveCaptureSeq = 0L
    private var liveTakeSeq = 0L
    private val importJobs = HashMap<ImportSlot, Job>()

    fun nextLiveTakeId(prefix: String): String {
        liveTakeSeq += 1
        return "$prefix-$liveTakeSeq"
    }

    val practiceCue: PracticeCue
        get() = PracticeCoach.cue(frame)

    val inputBanner: String
        get() = overlayScene.sourceBanner

    val evaluationScopeLine: String
        get() = overlayScene.scopeLine

    val currentInputLabel: String
        get() = when {
            liveCapture.isRecording && liveCapture.state.kind == LiveInputKind.MICROPHONE_MONO ->
                "麦克风单音采集（软件接线，不是头显验收）"
            liveCapture.isRecording && liveCapture.state.kind == LiveInputKind.MIDI_EVENTS ->
                "MIDI 事件采集（软件接线，只核对准键与时间）"
            overlayScene.source == InputSource.MICROPHONE_MONO ->
                InputSource.MICROPHONE_MONO.label
            overlayScene.source == InputSource.MIDI_EVENTS ->
                InputSource.MIDI_EVENTS.label
            overlayScene.source == InputSource.USER_WAV_FILE ->
                InputSource.USER_WAV_FILE.label
            else -> INPUT_LABEL
        }

    val currentDeviceNote: String
        get() = when {
            liveCapture.isRecording || overlayScene.source == InputSource.MICROPHONE_MONO || overlayScene.source == InputSource.MIDI_EVENTS ->
                EvaluationPolicy.SOFTWARE_WIRING_NOTE
            else -> DEVICE_NOTE
        }

    fun toggleMode() {
        mode = if (mode == ViewMode.PROFESSIONAL) ViewMode.PRACTICE else ViewMode.PROFESSIONAL
    }

    /** 开场：用户选了「我在练琴」。 */
    fun enterPractice() {
        phase = AppPhase.PRACTICE
        mode = ViewMode.PRACTICE
        practiceStatus = "练习线：先听一遍示范，再录你自己的那一遍。"
    }

    /** 开场：用户选了「我在工作」。 */
    fun enterProfessional() {
        phase = AppPhase.PROFESSIONAL
        mode = ViewMode.PROFESSIONAL
        practiceStatus = "专业线：导入一段录音，走进频谱里找问题段，再做修音对照。"
    }

    /** 回到开场，用户可以换身份。 */
    fun backToWelcome() {
        phase = AppPhase.WELCOME
    }

    /**
     * 请求打开频谱窗与动态窗。舞台侧订阅这个计数变化。
     * 放在这里是为了让控制台窗不必自己拿空间导航器。
     */
    var openAnalysisRequest by mutableStateOf(0)
        private set

    fun requestOpenAnalysisWindows() {
        openAnalysisRequest += 1
    }

    /**
     * 两次实时采集之间的比较。开麦与 MIDI 每采一次产生一条 take，
     * 上一条留在 previousLiveAlignment 里，这里按同一套对齐口径比。
     */
    val liveComparison: TakeComparison?
        get() {
            val previous = previousLiveAlignment ?: return null
            val current = liveAlignment ?: return null
            return TakeComparator.compare(previous.take, current.take)
        }

    fun publish(next: AnalysisFrame) {
        frame = next
    }

    fun markPlaying(value: Boolean) {
        playing = value
    }

    fun updateProbe(next: InteractionProbe?, following: Boolean) {
        probe = next
        followingHand = following
        val overlayId = next?.overlayId
        if (next?.kind == InteractionProbe.Kind.OVERLAY && overlayId != null) {
            selectOverlay(overlayId)
        }
        if (next?.kind == InteractionProbe.Kind.FAN) {
            maybeRequestFanBandListen(next)
        }
    }

    /**
     * 由舞台每帧写入缺陷墙状态与官方头显走近结果。
     * 走近可突出一带并走同一路带限试听；一路对象音不能多面同时出声。
     * 跟手或叠合点选时不抢 probe。
     */
    fun publishHouseRuntime(defectStatus: String, approachIndex: Int?, approachNote: String) {
        if (defectWallStatus != defectStatus) defectWallStatus = defectStatus
        if (approachStatus != approachNote) approachStatus = approachNote
        if (approachBandIndex != approachIndex) approachBandIndex = approachIndex
        if (followingHand) return
        if (probe?.kind == InteractionProbe.Kind.OVERLAY) return
        if (approachIndex == null || approachIndex !in 0 until StageMapping.BANDS) return
        if (probe?.kind == InteractionProbe.Kind.FAN && probe?.bandIndex == approachIndex) {
            return
        }
        val (lo, hi) = StageMapping.bandHzRange(approachIndex)
        val energy = StageMapping.bandEnergy(frame.spectrum, frame.spectrumHzPerBin, approachIndex)
        val next = InteractionProbe(
            kind = InteractionProbe.Kind.FAN,
            bandIndex = approachIndex,
            bandHzLow = lo,
            bandHzHigh = hi,
            bandEnergy = energy,
        )
        probe = next
        maybeRequestFanBandListen(next)
    }

    fun clearFollow() {
        followingHand = false
    }

    fun requestDemoPlay(rendition: PracticeFragments.Rendition) {
        invalidateInFlightImports("正在播放${rendition.label}。在途导入已失效，已成功的用户文件未改写成示范。")
        requestSeq += 1
        overlayFocus = OverlayContentKind.DEMO
        practiceStatus = "正在播放${rendition.label}。这是内置合成示范，不会记为用户第一遍或重奏。${EvaluationPolicy.PRERECORDED_BANNER}。"
        demoPausedForPractice = true
        clearFanBandListenRequest()
        practiceRequest = PracticeSessionRequest(
            id = requestSeq,
            action = PracticeSessionRequest.Action.PLAY,
            rendition = rendition,
        )
    }

    fun requestResumeDemo() {
        invalidateInFlightImports("已恢复舞台演示回放。在途导入已失效，已成功的用户文件未被改写。")
        requestSeq += 1
        overlayFocus = OverlayContentKind.DEMO
        demoPausedForPractice = false
        practiceStatus = "已恢复舞台演示回放（合成音轨，非真麦）。在途导入已失效。"
        clearFanBandListenRequest()
        practiceRequest = PracticeSessionRequest(
            id = requestSeq,
            action = PracticeSessionRequest.Action.RESUME_DEMO,
        )
    }

    fun onPracticeCancelled() {
        practiceStatus = "示范播放被打断。用户已导入的第一遍/重奏未被改写。"
        playing = false
    }

    fun completeDemo(frames: List<AnalysisFrame>, rendition: PracticeFragments.Rendition) {
        val events = NoteSegmenter().segment(frames)
        val take = PracticeFragments.buildTake(
            takeId = rendition.id,
            events = events,
            rendition = rendition,
            source = InputSource.FILE_SYNTHETIC,
            sourceName = rendition.label,
        )
        val aligned = TakeComparator.alignWithProcessedReference(take)
        if (rendition == PracticeFragments.Rendition.RETAKE && lastDemoAlignment != null) {
            previousDemoAlignment = lastDemoAlignment
        } else if (rendition == PracticeFragments.Rendition.FIRST_TAKE || rendition == PracticeFragments.Rendition.MISSING_TAKE) {
            previousDemoAlignment = null
        }
        lastDemoAlignment = aligned
        overlayFocus = OverlayContentKind.DEMO
        practiceStatus =
            "已播放${rendition.label}（${InputSource.FILE_SYNTHETIC.label}）。未写入用户第一遍或重奏。稳定音 ${events.count { it.stable }} 个。${EvaluationPolicy.PRERECORDED_BANNER}。"
        playing = false
        rebuildOverlay()
    }

    fun setPracticeReferenceConfirmed(confirmed: Boolean) {
        userImports.setReferenceConfirmed(confirmed)
        syncImportState()
    }

    fun beginUserImport(slotId: String): ImportToken? {
        val slot = ImportSlot.fromId(slotId) ?: return null
        importJobs.remove(slot)?.cancel()
        val token = userImports.begin(slot)
        syncImportState()
        return token
    }

    fun replaceImportJob(slotId: String, job: Job) {
        val slot = ImportSlot.fromId(slotId) ?: return
        importJobs.remove(slot)?.cancel()
        importJobs[slot] = job
        job.invokeOnCompletion { importJobs.remove(slot, job) }
    }

    fun isImportCurrent(token: ImportToken): Boolean = userImports.isCurrent(token)

    fun publishUserImport(token: ImportToken, result: UserTakeLoadResult): ImportPublishResult {
        val outcome = userImports.publish(token, result)
        if (outcome == ImportPublishResult.ACCEPTED && userImports.state.lastAlignment != null) {
            overlayFocus = OverlayContentKind.USER_IMPORT
        }
        syncImportState()
        return outcome
    }

    fun onImportJobCancelled(token: ImportToken) {
        userImports.ignoreStale(token, "导入已取消或已失效。该槽没有恢复旧的成功结果，也没有回退到合成示范。")
        syncImportState()
    }

    fun invalidateInFlightImports(reason: String) {
        userImports.invalidateInFlight(reason)
        importJobs.values.forEach { it.cancel() }
        importJobs.clear()
        syncImportState()
    }

    fun failImport(reason: String) {
        // 尚未拿到令牌的预检失败（未确认、未选文件等）不改写已有槽位。
        practiceStatus = EvaluationPolicy.importFailureMessage(reason)
    }

    fun onImportCancelled() {
        practiceStatus = "已取消选择文件，没有改写第一遍或重奏。"
    }

    fun compareTakes() {
        userImports.compare()
        syncImportState()
    }

    fun cycleOverlayView() {
        overlayView = SpatialOverlay.cycleView(overlayView)
        rebuildOverlay()
        overlayStatus = "已切换到${SpatialOverlay.viewLabel(overlayView)}。这是轨道根节点的正交摆放，不是已验证的真机锚定。"
    }

    fun selectOverlay(memberId: String?) {
        overlayScene = overlayScene.copy(selectedId = memberId)
        val readout = SpatialOverlay.selectionReadout(overlayScene)
        overlayStatus = when {
            readout != null -> readout
            memberId == null -> "未选中构件。音分或毫秒只在选中后展开。"
            else -> "未找到该构件。"
        }
        if (readout != null) {
            probe = InteractionProbe(
                kind = InteractionProbe.Kind.OVERLAY,
                overlayId = memberId,
                overlayReadout = readout,
            )
        }
    }

    fun requestOverlayAudition(side: OverlayAuditionSide) {
        val plan = SpatialOverlay.auditionPlan(overlayScene, side)
        val clip = plan.clip
        if (!plan.available || clip == null) {
            overlayStatus = plan.reason ?: "无法试听。"
            return
        }
        demoPausedForPractice = true
        clearFanBandListenRequest()
        overlayAuditionSeq += 1
        overlayAuditionRequest = OverlayAuditionRequest(
            id = overlayAuditionSeq,
            clip = clip,
            side = side,
            banner = plan.banner,
            targetEntityName = plan.targetEntityName,
        )
        overlayStatus = "正在试听${clip.label}。${plan.banner}。$OVERLAY_SPATIAL_NOTE"
    }

    fun onOverlayAuditionFinished() {
        playing = false
        val side = overlayAuditionRequest?.side
        val banner = overlayAuditionRequest?.banner ?: overlayScene.sourceBanner
        overlayStatus = when (side) {
            OverlayAuditionSide.REFERENCE -> "已听完参考片段。$banner $OVERLAY_SPATIAL_NOTE"
            OverlayAuditionSide.PERFORMANCE -> "已听完实际对照片段。$banner $OVERLAY_SPATIAL_NOTE"
            null -> overlayStatus
        }
    }

    fun onOverlayAuditionCancelled() {
        playing = false
        overlayStatus = "试听被打断。${overlayScene.sourceBanner} $OVERLAY_SPATIAL_NOTE"
    }

    fun onOverlayAuditionBindFailed(reason: String) {
        playing = false
        overlayAuditionRequest = null
        overlayStatus = reason
    }

    fun reportMicPermissionDenied() {
        liveCapture.fail(LiveInputKind.MICROPHONE_MONO, EvaluationPolicy.PERMISSION_DENIED)
        syncLiveState()
        errorMessage = EvaluationPolicy.PERMISSION_DENIED
        overlayStatus = EvaluationPolicy.PERMISSION_DENIED
    }

    fun reportLiveDeviceMissing(kind: LiveInputKind) {
        liveCapture.fail(kind, EvaluationPolicy.DEVICE_MISSING)
        syncLiveState()
        errorMessage = EvaluationPolicy.DEVICE_MISSING
        overlayStatus = EvaluationPolicy.DEVICE_MISSING
    }

    fun requestStartLiveCapture(kind: LiveInputKind, permissionGranted: Boolean, deviceAvailable: Boolean): Boolean {
        if (!userImports.state.referenceConfirmed) {
            val reason = UserTakeFactory.bindRejected(false, PracticeFragments.REFERENCE_V1)
                ?: "未确认固定练习谱，已拒绝开始采集。"
            liveCapture.fail(kind, reason)
            syncLiveState()
            overlayStatus = reason
            practiceStatus = reason
            errorMessage = reason
            return false
        }
        if (!liveCapture.begin(kind, permissionGranted, deviceAvailable)) {
            syncLiveState()
            overlayStatus = liveCapture.state.status
            errorMessage = liveCapture.state.lastFailure
            return false
        }
        invalidateInFlightImports("正在开始实时采集。在途导入已失效，已成功的用户文件未改写。")
        demoPausedForPractice = true
        clearFanBandListenRequest()
        liveCaptureSeq += 1
        liveCaptureRequest = LiveCaptureRequest(
            id = liveCaptureSeq,
            action = LiveCaptureRequest.Action.START,
            kind = kind,
        )
        syncLiveState()
        overlayStatus = liveCapture.state.status
        return true
    }

    fun requestStopLiveCapture() {
        if (!liveCapture.isRecording) {
            syncLiveState()
            return
        }
        liveCaptureSeq += 1
        liveCaptureRequest = LiveCaptureRequest(
            id = liveCaptureSeq,
            action = LiveCaptureRequest.Action.STOP,
            kind = liveCapture.state.kind,
        )
        syncLiveState()
    }

    fun onLiveCaptureStarted() {
        markPlaying(false)
        syncLiveState()
        overlayStatus = liveCapture.state.status
    }

    fun completeLiveCapture(result: LiveCaptureResult) {
        val accepted = liveCapture.complete(result)
        if (accepted && result is LiveCaptureResult.Ok) {
            previousLiveAlignment = liveAlignment
            liveAlignment = TakeComparator.alignWithProcessedReference(result.take)
            overlayFocus = OverlayContentKind.LIVE_CAPTURE
        }
        syncLiveState()
        overlayStatus = liveCapture.state.status
        practiceStatus = liveCapture.state.status
        rebuildOverlay()
    }

    fun onLiveCaptureFailed(reason: String) {
        val kind = liveCapture.state.kind
        if (liveCapture.isRecording) {
            liveCapture.fail(kind, reason)
        } else if (liveCapture.state.phase != LiveCapturePhase.FAILED) {
            liveCapture.fail(kind, reason)
        }
        syncLiveState()
        errorMessage = reason
        overlayStatus = reason
        practiceStatus = reason
    }

    private fun syncLiveState() {
        liveStatus = liveCapture.state.status
    }

    fun rebuildOverlay() {
        val userCurrent = lastAlignment
        val userPrevious = when {
            comparison?.takeA != null && userCurrent != null && comparison?.takeB === userCurrent -> comparison?.takeA
            takeRetake != null && takeFirst != null && userCurrent?.take === takeRetake ->
                TakeComparator.alignWithProcessedReference(takeFirst!!)
            else -> null
        }
        val choice = OverlayContent.choose(
            preferred = overlayFocus,
            userCurrent = userCurrent,
            userPrevious = userPrevious,
            liveCurrent = liveAlignment,
            livePrevious = previousLiveAlignment,
            demoCurrent = lastDemoAlignment,
            demoPrevious = previousDemoAlignment,
        )
        overlayScene = SpatialOverlay.layout(
            reference = PracticeFragments.REFERENCE_V1,
            current = choice.current,
            previous = choice.previous,
            source = choice.source,
            view = overlayView,
            selectedId = overlayScene.selectedId,
        )
        if (overlayScene.selectedId != null) {
            val readout = SpatialOverlay.selectionReadout(overlayScene)
            if (readout != null) overlayStatus = readout
        }
    }

    private fun syncImportState() {
        val s = userImports.state
        takeFirst = s.first
        takeRetake = s.retake
        lastAlignment = s.lastAlignment
        comparison = s.comparison
        practiceStatus = s.status
        rebuildOverlay()
    }

    fun loadLabCorrectionHum() {
        val dry = LabCorrectionFixtures.humUnderTone()
        correctionSession = CorrectionWorkflow.start(LabCorrectionFixtures.HUM_FILE_ID, dry)
        correctionOperator = CorrectionOperatorKind.BAND_ATTENUATE
        correctionStartMs = 0L
        correctionEndMs = dry.durationMs
        correctionStatus = "已加载实验室夹具 lab-correction-hum-v1，默认句段为整段，操作是指定频段衰减（40–80 Hz，12 dB）。${CorrectionText.SOURCE_NOTE}"
    }

    fun loadLabCorrectionClicks() {
        val dry = LabCorrectionFixtures.clicksOnTone()
        correctionSession = CorrectionWorkflow.start(LabCorrectionFixtures.CLICK_FILE_ID, dry)
        correctionOperator = CorrectionOperatorKind.DE_CLICK
        correctionStartMs = 0L
        correctionEndMs = dry.durationMs
        correctionStatus = "已加载实验室夹具 lab-correction-click-v1，默认句段为整段，操作是保守去咕嗒。${CorrectionText.SOURCE_NOTE}"
    }

    fun selectCorrectionOperator(kind: CorrectionOperatorKind) {
        correctionOperator = kind
        correctionStatus = when (kind) {
            CorrectionOperatorKind.BAND_ATTENUATE ->
                "已选择指定频段衰减（实验室夹具默认 40–80 Hz，12 dB）。尚未生成预览。"
            CorrectionOperatorKind.DE_CLICK ->
                "已选择保守去咕嗒（邻域插值，不是专业去咔嗒）。尚未生成预览。"
        }
    }

    fun setCorrectionRange(startMs: Long, endMs: Long) {
        val duration = correctionSession?.dry?.durationMs ?: return
        val start = startMs.coerceAtLeast(0L)
        val end = endMs.coerceAtMost(duration)
        if (end <= start) {
            correctionStatus = "句段时间范围无效，未改音频。"
            return
        }
        correctionStartMs = start
        correctionEndMs = end
        correctionStatus = "已标记句段 ${start}–${end} ms。这只是预览范围，舞台拖动不会改音频。"
    }

    fun previewCorrection() {
        val session = correctionSession
        if (session == null) {
            correctionStatus = "请先加载实验室夹具。"
            return
        }
        val request = when (correctionOperator) {
            CorrectionOperatorKind.BAND_ATTENUATE -> CorrectionRequest(
                startMs = correctionStartMs,
                endMs = correctionEndMs,
                operator = CorrectionOperatorKind.BAND_ATTENUATE,
                band = LabCorrectionFixtures.INTERFERER_BAND,
                attenuationDb = 12.0,
            )
            CorrectionOperatorKind.DE_CLICK -> CorrectionRequest(
                startMs = correctionStartMs,
                endMs = correctionEndMs,
                operator = CorrectionOperatorKind.DE_CLICK,
            )
        }
        val next = CorrectionWorkflow.preview(session, request)
        correctionSession = next
        val result = next.preview
        correctionStatus = if (result == null) {
            "预览未生成。"
        } else {
            CorrectionPreview.claimLine(result)
        }
    }

    fun retainCorrection() {
        val session = correctionSession ?: return
        val next = CorrectionWorkflow.retain(session)
        correctionSession = next
        correctionStatus = CorrectionText.beforeAfterLine(next)
    }

    fun discardCorrection() {
        val session = correctionSession ?: return
        correctionSession = CorrectionWorkflow.discard(session)
        correctionStatus = "已撤销预览和保留的修前/修后对照。${CorrectionText.SOURCE_NOTE}"
    }

    fun requestCorrectionListen(side: CorrectionListenSide) {
        if (!CorrectionModeGate.correctionVisible(mode)) {
            correctionStatus = CorrectionText.PRACTICE_HIDES_CORRECTION
            return
        }
        val session = correctionSession
        if (session == null) {
            correctionStatus = "请先加载实验室夹具。"
            return
        }
        val clip = when (side) {
            CorrectionListenSide.DRY -> session.beforeAfter()?.first ?: session.dry
            CorrectionListenSide.WET -> session.beforeAfter()?.second ?: session.preview?.wet
        }
        if (clip == null) {
            correctionStatus = "还没有可试听的湿声。请先生成预览。"
            return
        }
        demoPausedForPractice = true
        clearFanBandListenRequest()
        correctionListenSeq += 1
        correctionListenRequest = CorrectionListenRequest(
            id = correctionListenSeq,
            clip = clip,
            side = side,
        )
        correctionStatus = "正在试听${clip.label}。${CorrectionText.SOURCE_NOTE} ${CorrectionText.DRAG_IS_VIEW_ONLY}"
    }

    fun onCorrectionListenFinished() {
        playing = false
        val side = correctionListenRequest?.side
        correctionStatus = when (side) {
            CorrectionListenSide.DRY -> "已听完修前（干声）。${CorrectionText.SOURCE_NOTE}"
            CorrectionListenSide.WET -> "已听完修后预览（保守处理，不是已修好）。${CorrectionText.SOURCE_NOTE}"
            null -> correctionStatus
        }
    }

    fun onCorrectionListenCancelled() {
        playing = false
        correctionStatus = "试听被打断。${CorrectionText.SOURCE_NOTE}"
    }

    private fun maybeRequestFanBandListen(probe: InteractionProbe) {
        val index = probe.bandIndex
        if (index == null || index !in 0 until StageMapping.BANDS) {
            fanBandListenStatus = "频带点选无效，未开播。${EvaluationPolicy.PRERECORDED_BANNER}。空间音频未头显验收。"
            return
        }
        if (fanBandListenRequest?.bandIndex == index) return
        val prepared = fanBandSource()
        val source = prepared.first
        val banner = prepared.second
        if (source == null) {
            fanBandListenStatus = banner + " 空间音频未头显验收。"
            return
        }
        val plan = BandIsolate.plan(source, index, banner)
        val isolated = plan.clip
        if (!plan.available || isolated == null) {
            fanBandListenStatus = (plan.reason ?: "无法带限试听。") + " " + plan.banner + "。空间音频未头显验收。"
            return
        }
        demoPausedForPractice = true
        fanBandListenSeq += 1
        fanBandListenRequest = FanBandListenRequest(
            id = fanBandListenSeq,
            bandIndex = plan.bandIndex,
            clip = isolated,
            entityName = plan.entityName,
            banner = plan.banner,
            bandHzLow = plan.bandHzLow,
            bandHzHigh = plan.bandHzHigh,
        )
        fanBandListenStatus = "正在试听第 " + (index + 1) + " 带（" + plan.bandHzLow.toInt() + "–" + plan.bandHzHigh.toInt() + " Hz）。" + plan.banner + "。空间音频未头显验收。"
    }

    private fun fanBandSource(): Pair<PcmClip?, String> {
        when (overlayFocus) {
            OverlayContentKind.USER_IMPORT -> {
                if (!userImports.state.referenceConfirmed) {
                    return null to "练习谱尚未经现有导入流程确认，不能用合成音色冒充实际演奏做频带试听。"
                }
                val take = lastAlignment?.take ?: userImports.state.retake ?: userImports.state.first
                if (take == null || take.fragmentId != PracticeFragments.ID_V1 || take.source != InputSource.USER_WAV_FILE) {
                    return null to "当前用户导入不是已确认的 " + PracticeFragments.ID_V1 + "，不能做频带试听。"
                }
                val audio = take.audio
                if (audio == null || audio.samples.isEmpty()) {
                    return null to "用户导入未保留原波形，无法带限试听。未改用合成音色冒充实际演奏。"
                }
                return audio to EvaluationPolicy.sourceBanner(take.source)
            }
            OverlayContentKind.LIVE_CAPTURE -> {
                val take = liveAlignment?.take
                val reason = when (take?.source) {
                    InputSource.MIDI_EVENTS -> "MIDI 事件没有声学录音，不能用合成音色冒充实际演奏做频带试听。"
                    InputSource.MICROPHONE_MONO -> "麦克风采集没有可用于带限的原波形切片，不能用合成音色冒充实际演奏做频带试听。"
                    else -> "当前焦点不是默认演示或已确认的用户 WAV，不能做频带试听。"
                }
                return null to reason
            }
            OverlayContentKind.DEMO -> {
                val clip = PcmClip(
                    samples = Signals.demoMelody(FileDemoPlayer.SAMPLE_RATE),
                    sampleRate = FileDemoPlayer.SAMPLE_RATE,
                    label = "合成演示旋律（${EvaluationPolicy.PRERECORDED_BANNER}）",
                    sourceName = "signals-demo-melody",
                )
                return clip to EvaluationPolicy.PRERECORDED_BANNER
            }
        }
    }

    private fun clearFanBandListenRequest() {
        fanBandListenRequest = null
    }

    fun onFanBandListenFinished() {
        val request = fanBandListenRequest
        playing = false
        if (request == null) return
        fanBandListenRequest = null
        fanBandListenStatus = "已听完第 " + (request.bandIndex + 1) + " 带（" + request.bandHzLow.toInt() + "–" + request.bandHzHigh.toInt() + " Hz）。" + request.banner + "。空间音频未头显验收。"
    }

    fun onFanBandListenCancelled() {
        val banner = fanBandListenRequest?.banner ?: EvaluationPolicy.PRERECORDED_BANNER
        playing = false
        fanBandListenRequest = null
        fanBandListenStatus = "频带试听被打断。" + banner + "。空间音频未头显验收。"
    }

    fun onFanBandListenBindFailed(reason: String) {
        playing = false
        fanBandListenRequest = null
        fanBandListenStatus = reason
    }
}

data class OverlayAuditionRequest(
    val id: Long,
    val clip: PcmClip,
    val side: OverlayAuditionSide,
    val banner: String,
    val targetEntityName: String? = null,
)

data class FanBandListenRequest(
    val id: Long,
    val bandIndex: Int,
    val clip: PcmClip,
    val entityName: String,
    val banner: String,
    val bandHzLow: Double,
    val bandHzHigh: Double,
)


const val OVERLAY_SPATIAL_NOTE = "参考线框是图纸，青色是砌入；试听从该构件发出（空间音频未头显验收）。"

data class CorrectionListenRequest(
    val id: Long,
    val clip: PcmClip,
    val side: CorrectionListenSide,
)

enum class CorrectionListenSide { DRY, WET }

data class PracticeSessionRequest(
    val id: Long,
    val action: Action,
    val rendition: PracticeFragments.Rendition? = null,
) {
    enum class Action { PLAY, RESUME_DEMO }
}

data class LiveCaptureRequest(
    val id: Long,
    val action: Action,
    val kind: LiveInputKind? = null,
) {
    enum class Action { START, STOP }
}

