package com.spatialcoach.soundarchitecture.audio

import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class FanBandListenPlan(
    val available: Boolean,
    val bandIndex: Int,
    val bandHzLow: Double,
    val bandHzHigh: Double,
    val clip: PcmClip?,
    val entityName: String,
    val banner: String,
    val reason: String? = null,
)

/**
 * 按 [StageMapping.bandHzRange] 做带限，规划从已有 SaBand_{index} 发出的一路对象音。
 * 纯计算，不读 Android 文件，不调用修音预览。
 */
object BandIsolate {
    fun isolate(samples: FloatArray, sampleRate: Int, lowHz: Double, highHz: Double): FloatArray? {
        if (samples.isEmpty() || sampleRate <= 0) return null
        if (!lowHz.isFinite() || !highHz.isFinite() || lowHz <= 0.0 || highHz <= lowHz) return null
        val nyquist = sampleRate / 2.0
        if (lowHz >= nyquist) return null
        val hi = min(highHz, nyquist * 0.999)
        if (hi <= lowHz) return null
        val forward = applyBandpass(samples, sampleRate.toDouble(), lowHz, hi) ?: return null
        // 正向后再反向一遍，加深带外衰减，不改变中心相位观感。
        return applyBandpass(forward.reversedArray(), sampleRate.toDouble(), lowHz, hi)?.reversedArray()
    }

    fun plan(
        source: PcmClip,
        bandIndex: Int,
        banner: String = EvaluationPolicy.PRERECORDED_BANNER,
    ): FanBandListenPlan {
        val valid = bandIndex in 0 until StageMapping.BANDS
        val entityName = if (valid) "SaBand_$bandIndex" else ""
        val (lo, hi) = if (valid) StageMapping.bandHzRange(bandIndex) else 0.0 to 0.0
        fun fail(reason: String) = FanBandListenPlan(
            available = false,
            bandIndex = bandIndex,
            bandHzLow = lo,
            bandHzHigh = hi,
            clip = null,
            entityName = entityName,
            banner = banner,
            reason = reason,
        )
        if (!valid) return fail("频带序号无效，无法规划带限试听。")
        if (source.sampleRate <= 0 || source.samples.isEmpty()) {
            return fail("源音频为空或采样率无效，无法带限试听。")
        }
        val isolated = isolate(source.samples, source.sampleRate, lo, hi)
        if (isolated == null || isolated.isEmpty()) {
            return fail("带限计算失败，未开播。")
        }
        val label = source.label + " · 第" + (bandIndex + 1) + "带 " + lo.toInt() + "–" + hi.toInt() + " Hz（" + banner + "）"
        return FanBandListenPlan(
            available = true,
            bandIndex = bandIndex,
            bandHzLow = lo,
            bandHzHigh = hi,
            clip = PcmClip(
                samples = isolated,
                sampleRate = source.sampleRate,
                label = label,
                sourceName = source.sourceName,
            ),
            entityName = entityName,
            banner = banner,
        )
    }

    private fun applyBandpass(samples: FloatArray, sampleRate: Double, lowHz: Double, highHz: Double): FloatArray? {
        val hp = rbjHighpass(sampleRate, lowHz) ?: return null
        val lp = rbjLowpass(sampleRate, highHz) ?: return null
        val afterHp = hp.process(samples)
        return lp.process(afterHp)
    }

    private fun rbjLowpass(sampleRate: Double, f0: Double): Biquad? = rbjShelf(sampleRate, f0, highpass = false)
    private fun rbjHighpass(sampleRate: Double, f0: Double): Biquad? = rbjShelf(sampleRate, f0, highpass = true)

    private fun rbjShelf(sampleRate: Double, f0: Double, highpass: Boolean): Biquad? {
        if (f0 <= 0.0 || f0 >= sampleRate / 2.0) return null
        val w0 = 2.0 * Math.PI * f0 / sampleRate
        val cosw = cos(w0)
        val sinw = sin(w0)
        val q = 1.0 / sqrt(2.0)
        val alpha = sinw / (2.0 * q)
        val b0: Double
        val b1: Double
        val b2: Double
        if (highpass) {
            b0 = (1.0 + cosw) / 2.0
            b1 = -(1.0 + cosw)
            b2 = (1.0 + cosw) / 2.0
        } else {
            b0 = (1.0 - cosw) / 2.0
            b1 = 1.0 - cosw
            b2 = (1.0 - cosw) / 2.0
        }
        val a0 = 1.0 + alpha
        val a1 = -2.0 * cosw
        val a2 = 1.0 - alpha
        return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
    }

    private class Biquad(
        val b0: Double,
        val b1: Double,
        val b2: Double,
        val a1: Double,
        val a2: Double,
    ) {
        fun process(input: FloatArray): FloatArray {
            val out = FloatArray(input.size)
            var x1 = 0.0
            var x2 = 0.0
            var y1 = 0.0
            var y2 = 0.0
            for (i in input.indices) {
                val x0 = input[i].toDouble()
                val y0 = b0 * x0 + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
                out[i] = y0.toFloat()
                x2 = x1
                x1 = x0
                y2 = y1
                y1 = y0
            }
            return out
        }
    }
}
