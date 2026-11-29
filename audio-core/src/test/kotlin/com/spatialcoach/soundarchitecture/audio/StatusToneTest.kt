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
}
