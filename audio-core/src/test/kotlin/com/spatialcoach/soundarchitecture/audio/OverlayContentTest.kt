package com.spatialcoach.soundarchitecture.audio

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OverlayContentTest {

    private val sr = PracticeFragments.SAMPLE_RATE

    @Test
    fun preferDemoDoesNotFallBackToUserOrLiveEvenIfTheyExist() {
        val user = alignSquare("user-old", InputSource.USER_WAV_FILE, "old.wav", 0.4f)
        val live = alignSquare("mic-new", InputSource.MICROPHONE_MONO, "android-audiorecord", 0.9f)
        val demo = TakeComparator.align(
            PracticeFragments.buildTake(
                takeId = "demo",
                events = listOf(tone(0L, 400L)),
                source = InputSource.FILE_SYNTHETIC,
                sourceName = "内置示范",
            ),
            PracticeFragments.REFERENCE_V1,
        )
        val choice = OverlayContent.choose(
            preferred = OverlayContentKind.DEMO,
            userCurrent = user,
            liveCurrent = live,
            demoCurrent = demo,
        )
        assertEquals(OverlayContentKind.DEMO, choice.kind)
        assertEquals(InputSource.FILE_SYNTHETIC, choice.source)
        assertEquals(demo, choice.current)
    }

    @Test
    fun preferDemoWithNullDemoCurrentStillDoesNotFallBack() {
        val user = alignSquare("user-old", InputSource.USER_WAV_FILE, "old.wav", 0.4f)
        val live = alignSquare("mic-new", InputSource.MICROPHONE_MONO, "android-audiorecord", 0.9f)
        val choice = OverlayContent.choose(
            preferred = OverlayContentKind.DEMO,
            userCurrent = user,
            liveCurrent = live,
            demoCurrent = null,
        )
        assertEquals(OverlayContentKind.DEMO, choice.kind)
        assertEquals(InputSource.FILE_SYNTHETIC, choice.source)
        assertNull(choice.current)
    }

    @Test
    fun preferUserImportDoesNotSelectLiveWhenUserExists() {
        val user = alignSquare("user-new", InputSource.USER_WAV_FILE, "new.wav", 0.85f)
        val live = alignSquare("mic-old", InputSource.MICROPHONE_MONO, "android-audiorecord", 0.2f)
        val choice = OverlayContent.choose(
            preferred = OverlayContentKind.USER_IMPORT,
            userCurrent = user,
            liveCurrent = live,
        )
        assertEquals(OverlayContentKind.USER_IMPORT, choice.kind)
        assertEquals(InputSource.USER_WAV_FILE, choice.source)
        assertEquals(user.take, choice.current?.take)
    }

    @Test
    fun preferLiveCaptureCoversEarlierUserImport() {
        val user = alignSquare("user-old", InputSource.USER_WAV_FILE, "old.wav", 0.4f)
        val live = alignSquare("mic-new", InputSource.MICROPHONE_MONO, "android-audiorecord", 0.9f)
        val choice = OverlayContent.choose(
            preferred = OverlayContentKind.LIVE_CAPTURE,
            userCurrent = user,
            liveCurrent = live,
        )
        assertEquals(OverlayContentKind.LIVE_CAPTURE, choice.kind)
        assertEquals(InputSource.MICROPHONE_MONO, choice.source)
        assertEquals(live.take, choice.current?.take)

        val scene = SpatialOverlay.layout(
            reference = PracticeFragments.REFERENCE_V1,
            current = choice.current,
            previous = choice.previous,
            source = choice.source,
        )
        assertEquals(live.take, scene.currentTake)
        val member = scene.members.first { it.role == OverlayRole.PERFORMANCE }
        val plan = SpatialOverlay.auditionPlan(scene.copy(selectedId = member.id), OverlayAuditionSide.PERFORMANCE)
        assertTrue(plan.available, plan.reason ?: "ok")
        val clip = assertNotNull(plan.clip)
        assertTrue("麦克风单音原音频切片" in clip.label, clip.label)
        assertFalse("按分析音高合成" in clip.label)
        assertEquals("android-audiorecord", clip.sourceName)
        assertTrue(clip.samples.any { abs(it) > 0.7f })
    }

    @Test
    fun missingPreferredUserOrLiveFallsBackWithoutChangingSourceIdentity() {
        val user = alignSquare("user-only", InputSource.USER_WAV_FILE, "only.wav", 0.5f)
        val live = alignSquare("mic-only", InputSource.MICROPHONE_MONO, "android-audiorecord", 0.8f)
        val fromLiveWhenUserMissing = OverlayContent.choose(
            preferred = OverlayContentKind.USER_IMPORT,
            userCurrent = null,
            liveCurrent = live,
        )
        assertEquals(OverlayContentKind.LIVE_CAPTURE, fromLiveWhenUserMissing.kind)
        assertEquals(InputSource.MICROPHONE_MONO, fromLiveWhenUserMissing.source)
        assertEquals(live.take, fromLiveWhenUserMissing.current?.take)

        val fromUserWhenLiveMissing = OverlayContent.choose(
            preferred = OverlayContentKind.LIVE_CAPTURE,
            userCurrent = user,
            liveCurrent = null,
        )
        assertEquals(OverlayContentKind.USER_IMPORT, fromUserWhenLiveMissing.kind)
        assertEquals(InputSource.USER_WAV_FILE, fromUserWhenLiveMissing.source)
        assertEquals(user.take, fromUserWhenLiveMissing.current?.take)

        val bothMissing = OverlayContent.choose(
            preferred = OverlayContentKind.LIVE_CAPTURE,
            userCurrent = null,
            liveCurrent = null,
            demoCurrent = null,
        )
        assertEquals(OverlayContentKind.DEMO, bothMissing.kind)
        assertEquals(InputSource.FILE_SYNTHETIC, bothMissing.source)
        assertNull(bothMissing.current)
    }

    @Test
    fun userWavAndMicrophoneSliceFailureOrOutOfBoundsIsUnavailableAndNotSynthesized() {
        val userOob = takeWithAudio(
            takeId = "user-oob",
            source = InputSource.USER_WAV_FILE,
            sourceName = "oob.wav",
            label = "用户导入原音频（oob.wav，不是实时采集）",
            eventStartMs = 5_000L,
            eventEndMs = 5_400L,
        )
        val userPlan = performancePlan(userOob, InputSource.USER_WAV_FILE, startMs = 5_000L, endMs = 5_400L)
        assertFalse(userPlan.available)
        assertNull(userPlan.clip)
        assertTrue("未改用合成音色冒充实际录音" in (userPlan.reason ?: ""), userPlan.reason ?: "missing")
        assertTrue("越界" in (userPlan.reason ?: ""), userPlan.reason ?: "missing")

        val micMissing = PracticeFragments.buildTake(
            takeId = "mic-no-audio",
            events = listOf(tone(0L, 400L)),
            source = InputSource.MICROPHONE_MONO,
            sourceName = "android-audiorecord",
            audioDurationMs = 400L,
            timeWindowStartMs = 0L,
            timeWindowEndMs = 400L,
            audio = null,
        )
        val micPlan = performancePlan(micMissing, InputSource.MICROPHONE_MONO)
        assertFalse(micPlan.available)
        assertNull(micPlan.clip)
        assertTrue("未改用合成音色冒充实际录音" in (micPlan.reason ?: ""), micPlan.reason ?: "missing")
        assertTrue("没有保留原音频切片" in (micPlan.reason ?: ""), micPlan.reason ?: "missing")
    }

    @Test
    fun syntheticPreviewLabelStaysAnalysisSynthAndIsNotClaimedAsLivePerformance() {
        val demo = PracticeFragments.buildTake(
            takeId = "demo-synth",
            events = listOf(tone(0L, 400L)),
            source = InputSource.FILE_SYNTHETIC,
            sourceName = "内置示范",
        )
        val plan = performancePlan(demo, InputSource.FILE_SYNTHETIC)
        assertTrue(plan.available, plan.reason ?: "ok")
        val clip = assertNotNull(plan.clip)
        assertTrue("按分析音高合成对照" in clip.label, clip.label)
        assertFalse("实际演奏" in clip.label, clip.label)
        assertTrue(plan.prerecorded)
    }

    private fun alignSquare(takeId: String, source: InputSource, sourceName: String, peak: Float): TakeAlignment {
        val startSample = 8_000
        val endSample = 12_000
        val original = FloatArray(sr) { 0f }
        for (i in startSample until endSample) {
            original[i] = if (i % 2 == 0) peak else -peak
        }
        val startMs = (startSample.toLong() * 1000L) / sr
        val endMs = (endSample.toLong() * 1000L) / sr
        val take = PracticeFragments.buildTake(
            takeId = takeId,
            events = listOf(tone(startMs, endMs)),
            source = source,
            sourceName = sourceName,
            audioDurationMs = 1000L,
            timeWindowStartMs = 0L,
            timeWindowEndMs = 1000L,
            audio = PcmClip(original, sr, sourceName, sourceName),
        )
        return TakeComparator.align(take, PracticeFragments.REFERENCE_V1)
    }

    private fun takeWithAudio(
        takeId: String,
        source: InputSource,
        sourceName: String,
        label: String,
        eventStartMs: Long,
        eventEndMs: Long,
    ): PerformanceTake {
        return PracticeFragments.buildTake(
            takeId = takeId,
            events = listOf(tone(eventStartMs, eventEndMs)),
            source = source,
            sourceName = sourceName,
            audioDurationMs = 1000L,
            timeWindowStartMs = 0L,
            timeWindowEndMs = 1000L,
            audio = PcmClip(FloatArray(sr) { 0.1f }, sr, label, sourceName),
        )
    }

    private fun performancePlan(
        take: PerformanceTake,
        source: InputSource,
        startMs: Long? = null,
        endMs: Long? = null,
    ): OverlayAuditionPlan {
        val aligned = TakeComparator.align(take, PracticeFragments.REFERENCE_V1)
        val scene = SpatialOverlay.layout(
            PracticeFragments.REFERENCE_V1,
            current = aligned,
            source = source,
        )
        var member = scene.members.first { it.role == OverlayRole.PERFORMANCE }
        if (startMs != null && endMs != null) {
            member = member.copy(auditionStartMs = startMs, auditionEndMs = endMs)
        }
        return SpatialOverlay.auditionPlan(scene.copy(selectedId = member.id), OverlayAuditionSide.PERFORMANCE, member)
    }

    private fun tone(startMs: Long, endMs: Long): NoteEvent = NoteEvent(
        startMs = startMs,
        endMs = endMs,
        pitchHz = Tuning.hzFromMidi(69.0),
        midi = 69,
        noteName = "A4",
        centsVsNearest = 0.0,
        pitchConfidence = 0.9,
        stable = true,
        glideSuspected = false,
    )
}
