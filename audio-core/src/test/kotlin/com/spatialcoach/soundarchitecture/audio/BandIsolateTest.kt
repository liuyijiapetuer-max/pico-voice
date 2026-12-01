package com.spatialcoach.soundarchitecture.audio

import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BandIsolateTest {

    @Test
    fun oneHundredTwentyFiveHertzSurvivesItsBandBetterThanFourKilohertz() {
        val sr = 44_100
        val n = sr
        val idx = StageMapping.bandIndexFromHz(125.0)
        assertNotNull(idx)
        val (lo, hi) = StageMapping.bandHzRange(idx!!)
        assertTrue(125.0 >= lo && 125.0 < hi)
        val isolated125 = BandIsolate.isolate(Signals.sine(125.0, sr, n), sr, lo, hi)
        val isolated4k = BandIsolate.isolate(Signals.sine(4000.0, sr, n), sr, lo, hi)
        assertNotNull(isolated125)
        assertNotNull(isolated4k)
        val energy125 = rms(isolated125!!)
        val energy4k = rms(isolated4k!!)
        assertTrue(energy125 > energy4k * 8.0, "in-band=$energy125 out-of-band=$energy4k lo=$lo hi=$hi")
    }

    @Test
    fun planNamesExistingFanEntityAndUsesBandHzRange() {
        val source = demoClip()
        val idx = StageMapping.bandIndexFromHz(125.0)!!
        val plan = BandIsolate.plan(source, idx)
        assertTrue(plan.available)
        assertNotNull(plan.clip)
        assertEquals("SaBand_$idx", plan.entityName)
        assertEquals(idx, StageMapping.fanIndex(plan.entityName))
        assertTrue(StageMapping.isFanEntity(plan.entityName))
        val (lo, hi) = StageMapping.bandHzRange(idx)
        assertEquals(lo, plan.bandHzLow)
        assertEquals(hi, plan.bandHzHigh)
        assertEquals(idx, plan.bandIndex)
    }

    @Test
    fun illegalSourceOrIndexIsUnavailableWithoutClip() {
        val source = demoClip()
        val badIndex = BandIsolate.plan(source, -1)
        assertFalse(badIndex.available)
        assertNull(badIndex.clip)
        val tooHigh = BandIsolate.plan(source, StageMapping.BANDS)
        assertFalse(tooHigh.available)
        assertNull(tooHigh.clip)
        val empty = BandIsolate.plan(
            PcmClip(floatArrayOf(), 44_100, "空", "empty"),
            0,
        )
        assertFalse(empty.available)
        assertNull(empty.clip)
        val badRate = BandIsolate.plan(
            PcmClip(Signals.sine(125.0, 44_100, 1024), 0, "坏采样率", "bad-rate"),
            0,
        )
        assertFalse(badRate.available)
        assertNull(badRate.clip)
    }

    @Test
    fun defaultDemoPlanIsPrerecordedAndNotHeadsetVerified() {
        val plan = BandIsolate.plan(demoClip(), StageMapping.bandIndexFromHz(125.0)!!)
        assertTrue(plan.available)
        val label = plan.clip!!.label
        val text = plan.banner + " " + label
        assertTrue("预录" in text)
        assertFalse("头显已验" in text)
        assertFalse("实时拾音已验收" in text)
        assertFalse("实时拾音" in label)
    }

    @Test
    fun planCoversExactlyOneBand() {
        val idx = 3
        val plan = BandIsolate.plan(demoClip(), idx)
        assertEquals(idx, plan.bandIndex)
        assertEquals("SaBand_3", plan.entityName)
        assertEquals(3, StageMapping.fanIndex(plan.entityName))
    }

    private fun demoClip(): PcmClip = PcmClip(
        samples = Signals.demoMelody(44_100),
        sampleRate = 44_100,
        label = "合成演示旋律（预录音 / 文件回放，不是实时采集）",
        sourceName = "signals-demo-melody",
    )

    private fun rms(samples: FloatArray): Double {
        if (samples.isEmpty()) return 0.0
        var acc = 0.0
        for (s in samples) acc += s.toDouble() * s.toDouble()
        return sqrt(acc / samples.size)
    }
}