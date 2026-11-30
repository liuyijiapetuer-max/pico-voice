package com.spatialcoach.soundarchitecture.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StatusToneTest {

    @Test
    fun failureConstantsAreAlert() {
        val constants = listOf(
            EvaluationPolicy.PERMISSION_DENIED,
            EvaluationPolicy.DEVICE_MISSING,
            EvaluationPolicy.MIDI_NO_NOTES,
            EvaluationPolicy.MIC_NO_AUDIO,
        )
        for (message in constants) {
            assertEquals(StatusTone.ALERT, StatusTone.classify(message), message)
        }
        val importFailure = EvaluationPolicy.importFailureMessage("格式不支持。")
        assertTrue(importFailure.startsWith(EvaluationPolicy.IMPORT_FAILED_PREFIX), importFailure)
        assertEquals(StatusTone.ALERT, StatusTone.classify(importFailure), importFailure)
        assertEquals(
            StatusTone.ALERT,
            StatusTone.classify(UserTakeFactory.bindRejected(false, PracticeFragments.REFERENCE_V1)),
        )
        assertEquals(StatusTone.ALERT, StatusTone.classify(StatusTone.UNCONFIRMED_CAPTURE_REJECTED))
    }

    @Test
    fun liveCaptureFailedPhaseAndLastFailureAreAlert() {
        val coordinator = LiveCaptureCoordinator()
        coordinator.fail(LiveInputKind.MICROPHONE_MONO, EvaluationPolicy.PERMISSION_DENIED)
        assertEquals(LiveCapturePhase.FAILED, coordinator.state.phase)
        assertEquals(EvaluationPolicy.PERMISSION_DENIED, coordinator.state.lastFailure)
        assertEquals(StatusTone.ALERT, StatusTone.classifyLive(coordinator.state))
        assertEquals(StatusTone.ALERT, StatusTone.classify(coordinator.state.status, live = coordinator.state))

        val audioRecord = "AudioRecord 未能进入 RECORDSTATE_RECORDING，已停止采集。未改用未标明的预录冒充实时。"
        coordinator.fail(LiveInputKind.MICROPHONE_MONO, audioRecord)
        assertEquals(LiveCapturePhase.FAILED, coordinator.state.phase)
        assertEquals(audioRecord, coordinator.state.lastFailure)
        assertEquals(StatusTone.ALERT, StatusTone.classify(audioRecord, live = coordinator.state))
        assertEquals(StatusTone.ALERT, StatusTone.classify(coordinator.state.status, live = coordinator.state))
    }

    @Test
    fun doesNotTreatArbitraryFailureSubstringAsAlert() {
        val note = "这是预录音说明，文案里提到不要把导入失败误当成实时，但本句不是一条失败提示。"
        assertFalse(note == EvaluationPolicy.PERMISSION_DENIED)
        assertFalse(note.startsWith(EvaluationPolicy.IMPORT_FAILED_PREFIX))
        assertNotEquals(StatusTone.ALERT, StatusTone.classify(note), note)
    }

    @Test
    fun prerecordAndNotYetImportedAreNotGood() {
        val messages = listOf(
            "尚未导入用户演奏",
            "尚未加载实验室夹具",
            "尚未开始实时采集。默认启动仍是文件回放。",
            "参考轨道已按 A4–C5–G4–E4 摆出白线框。" + EvaluationPolicy.PRERECORDED_BANNER + "。" + EvaluationPolicy.UNANCHORED_PLACEMENT,
            "正在播放第一遍示范。这是内置合成示范，不会记为用户第一遍或重奏。" + EvaluationPolicy.PRERECORDED_BANNER + "。",
            "已播放第一遍示范（" + InputSource.FILE_SYNTHETIC.label + "）。未写入用户第一遍或重奏。稳定音 4 个。" + EvaluationPolicy.PRERECORDED_BANNER + "。",
            "正在试听参考片段。" + EvaluationPolicy.PRERECORDED_BANNER,
            "已听完参考片段。" + EvaluationPolicy.PRERECORDED_BANNER,
            "已听完实际对照片段。" + EvaluationPolicy.PRERECORDED_BANNER,
        )
        for (message in messages) {
            val tone = StatusTone.classify(message)
            assertEquals(StatusTone.NEUTRAL, tone, message)
            assertNotEquals(StatusTone.OK, tone, message)
        }
    }

    @Test
    fun rejectedComparisonAndUnavailableAuditionAreAlert() {
        assertEquals(
            StatusTone.ALERT,
            StatusTone.classifyRejectedReason("未确认固定练习谱，不能比较。"),
        )
        assertEquals(
            StatusTone.ALERT,
            StatusTone.classify("需要先导入用户的第一遍和重奏（录音文件），才能比较。内置示范不能代替。"),
        )
        assertEquals(
            StatusTone.ALERT,
            StatusTone.classify("未确认两遍都是固定练习谱 " + PracticeFragments.ID_V1 + " 的演奏，不能比较。"),
        )
        assertEquals(
            StatusTone.ALERT,
            StatusTone.classify("节拍参考不同，不能比较。"),
        )
        assertEquals(StatusTone.ALERT, StatusTone.classifyRejectedReason(null))
        assertEquals(StatusTone.ALERT, StatusTone.classify("不能比较", isRejectedReason = true))

        val noSelection = SpatialOverlay.auditionPlan(SpatialOverlay.layout(), OverlayAuditionSide.REFERENCE)
        assertFalse(noSelection.available)
        assertEquals(StatusTone.ALERT, StatusTone.classifyAudition(noSelection))
        assertEquals(StatusTone.ALERT, StatusTone.classify(noSelection.reason, auditionAvailable = noSelection.available))
        assertEquals(StatusTone.ALERT, StatusTone.classify(StatusTone.AUDITION_UNAVAILABLE_FALLBACK))
        assertEquals(
            StatusTone.ALERT,
            StatusTone.classify("MIDI 事件没有声学录音，不能用合成音色冒充实际演奏。可试听参考音符。"),
        )
        assertEquals(
            StatusTone.ALERT,
            StatusTone.classify("用户导入原音频切片窗口无效或越界，无法试听实际演奏。未改用合成音色冒充实际录音。"),
        )
        assertEquals(
            StatusTone.ALERT,
            StatusTone.classify("这次麦克风采集的原音频切片窗口无效或越界，无法试听实际演奏。未改用合成音色冒充实际录音。"),
        )
    }

    @Test
    fun completedCaptureAndReadableAlignmentAreOk() {
        assertEquals(
            StatusTone.OK,
            StatusTone.classify("已完成麦克风单音采集：麦克风单音。稳定音 4 个。" + EvaluationPolicy.SOFTWARE_WIRING_NOTE + " " + EvaluationPolicy.LIVE_CAPTURE_NOT_USER_SLOT),
        )
        assertEquals(
            StatusTone.OK,
            StatusTone.classify("已导入第一遍：用户文件 demo.wav。稳定音 4 个。"),
        )
        assertEquals(
            StatusTone.OK,
            StatusTone.classify("已按确认的固定练习谱 " + PracticeFragments.ID_V1 + " 比较用户第一遍与重奏。缺/多音仅在可判定时显示确定计数。"),
        )
        assertEquals(StatusTone.OK, StatusTone.classify("参考线框  第1拍  A4  时值 500 ms"))
        assertEquals(StatusTone.OK, StatusTone.classify("演奏 A4  第1拍  音分 +8  时差 +12 ms  " + EvaluationPolicy.FILE_SCOPE))
    }

    @Test
    fun busyAndCancelledWithoutFailedPhaseAreWarn() {
        assertEquals(StatusTone.WARN, StatusTone.classify(EvaluationPolicy.CAPTURE_BUSY))
        assertEquals(StatusTone.WARN, StatusTone.classify(EvaluationPolicy.CAPTURE_CANCELLED))
        assertEquals(StatusTone.WARN, StatusTone.classify("试听被打断。" + EvaluationPolicy.PRERECORDED_BANNER))
    }

    @Test
    fun correctionStatusMessagesAreNotOk() {
        assertEquals(StatusTone.NEUTRAL, StatusTone.classify("尚未加载实验室夹具"))
        assertEquals(StatusTone.WARN, StatusTone.classify("试听被打断。"))
        assertEquals(StatusTone.WARN, StatusTone.classify(StatusTone.CORRECTION_LOAD_FIXTURE_FIRST))
        assertEquals(StatusTone.WARN, StatusTone.classify(StatusTone.CORRECTION_INVALID_SEGMENT))
        assertEquals(StatusTone.WARN, StatusTone.classify(StatusTone.CORRECTION_NO_WET_AUDITION))
        assertNotEquals(StatusTone.OK, StatusTone.classify(StatusTone.CORRECTION_LOAD_FIXTURE_FIRST))
        assertNotEquals(StatusTone.OK, StatusTone.classify(StatusTone.CORRECTION_INVALID_SEGMENT))
        assertNotEquals(StatusTone.OK, StatusTone.classify(StatusTone.CORRECTION_NO_WET_AUDITION))
        val loaded = "已加载实验室夹具 lab-correction-hum-v1，默认句段为整段，操作是指定频段衰减（40–80 Hz，12 dB）。" + CorrectionText.SOURCE_NOTE
        assertNotEquals(StatusTone.OK, StatusTone.classify(loaded), "fixture load is not professional correction done")
    }

    @Test
    fun practiceCueColorsByPitchLabelNotSentenceFailureSubstring() {
        val stable = PracticeCue(
            pitchLabel = "音准稳定（A4）",
            rhythmLabel = "起音间隔比较稳",
            loudnessLabel = "力度适中",
            sentence = StatusTone.CUE_STABLE_KEEP_SENTENCE,
        )
        assertEquals(StatusTone.OK, StatusTone.classifyCue(stable))

        val sharp = PracticeCue(
            pitchLabel = "偏高约 25 音分",
            rhythmLabel = "起音间隔比较稳",
            loudnessLabel = "力度适中",
            sentence = "对着 A4，再低一点。",
        )
        assertEquals(StatusTone.WARN, StatusTone.classifyCue(sharp))
        assertNotEquals(StatusTone.OK, StatusTone.classifyCue(sharp))

        val flat = PracticeCue(
            pitchLabel = "偏低约 18 音分",
            rhythmLabel = "起音间隔比较稳",
            loudnessLabel = "力度适中",
            sentence = "对着 A4，再抬高一点。",
        )
        assertEquals(StatusTone.WARN, StatusTone.classifyCue(flat))
        assertNotEquals(StatusTone.OK, StatusTone.classifyCue(flat))

        val missing = PracticeCue(
            pitchLabel = StatusTone.CUE_NO_STABLE_PITCH,
            rhythmLabel = "还没有稳定的起音间隔",
            loudnessLabel = "几乎没有声音",
            sentence = "现在很安静，弹出一个单音看看音准。",
        )
        assertEquals(StatusTone.WARN, StatusTone.classifyCue(missing))
        assertNotEquals(StatusTone.OK, StatusTone.classifyCue(missing))

        val mentionsFailureButNotFailureStatus = PracticeCue(
            pitchLabel = "音准稳定（A4）",
            rhythmLabel = "起音间隔比较稳",
            loudnessLabel = "力度适中",
            sentence = "音准已经稳住了，力度再大一点。",
        )
        assertNotEquals(StatusTone.OK, StatusTone.classifyCue(mentionsFailureButNotFailureStatus))
        assertEquals(StatusTone.NEUTRAL, StatusTone.classifyCue(mentionsFailureButNotFailureStatus))
    }

}
