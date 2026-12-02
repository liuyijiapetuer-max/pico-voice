package com.spatialcoach.soundarchitecture.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import com.pico.spatial.audio.SpatialAudioTrackExtension
import com.pico.spatial.core.ecs.Entity
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 一路 PCM 对象音：在 AudioTrack.Builder.build() 之前用
 * [SpatialAudioTrackExtension] 绑到传入的一个 Entity。
 * 绑定失败不会退回非空间 AudioTrack。一次只持有一路 track。
 * 声音房子的带限声源绑在对应 Entity 上，距离/方位交给官方 OBJECT 模式；
 * 未加应用侧距离增益，这不是自研 HRTF。一路 track 无法让附近多面同时出声。
 * 空间音频未头显验收。
 */
class SpatialClipPlayer(
    private val onFrame: (AnalysisFrame) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    private var track: AudioTrack? = null
    private var extension: SpatialAudioTrackExtension? = null
    private var pendingClip: PcmClip? = null

    /**
     * 必须在主线程调用：按官方 API 配置 OBJECT 模式并 [SpatialAudioTrackExtension.attachToEntityWithBuilder]。
     * 成功后 [stream] 可在后台线程写 PCM。
     */
    fun prepare(clip: PcmClip, targetEntity: Entity): String? {
        stop()
        if (Looper.myLooper() != Looper.getMainLooper()) {
            return "空间音频绑定必须在主线程完成，未开播。未改用非空间播放器。空间音频未头显验收。"
        }
        val sampleRate = clip.sampleRate
        val samples = clip.samples
        if (sampleRate <= 0 || samples.isEmpty()) {
            return "试听片段无效，未开播。空间音频未头显验收。"
        }
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val builder = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build(),
            )
            .setBufferSizeInBytes(minBuf.coerceAtLeast(sampleRate / 5))
            .setTransferMode(AudioTrack.MODE_STREAM)
        val ext = SpatialAudioTrackExtension()
        try {
            ext.spatialAudioTrackExtensionConfig(
                SpatialAudioTrackExtension.SpatialAudioMode.OBJECT,
                false,
                builder,
            )
            ext.attachToEntityWithBuilder(targetEntity, builder)
            val audioTrack = builder.build()
            if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { audioTrack.release() }
                ext.release()
                return "空间 AudioTrack 未初始化，未开播。未改用非空间播放器。空间音频未头显验收。"
            }
            extension = ext
            track = audioTrack
            pendingClip = clip
            audioTrack.play()
            if (!running.compareAndSet(false, true)) {
                releaseAll()
                return "已有一路对象音在播，未重叠开第二路。空间音频未头显验收。"
            }
            return null
        } catch (error: Throwable) {
            ext.release()
            releaseAll()
            val detail = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
            return "空间音频绑定失败（$detail），未开播。未改用非空间播放器。空间音频未头显验收。"
        }
    }

    /** 在 [prepare] 成功后调用，写入带限或叠合 PCM，直到结束或 [stop]。 */
    fun stream(): Boolean {
        val audioTrack = track ?: return false
        val clip = pendingClip ?: return false
        val samples = clip.samples
        val engine = AnalysisEngine(sampleRate = clip.sampleRate, fftSize = 2048, hopSize = 512)
        val hop = 512
        val shortBuf = ShortArray(hop)
        var completed = false
        try {
            var cursor = 0
            while (running.get() && cursor < samples.size) {
                val n = minOf(hop, samples.size - cursor)
                val slice = FloatArray(n)
                for (i in 0 until n) {
                    val s = samples[cursor + i]
                    slice[i] = s
                    shortBuf[i] = (s * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                }
                cursor += n
                audioTrack.write(shortBuf, 0, n)
                val frames = engine.push(slice)
                if (frames.isNotEmpty()) {
                    val latest = frames.last()
                    mainHandler.post { onFrame(latest) }
                }
            }
            completed = running.get() && cursor >= samples.size
        } finally {
            running.set(false)
            releaseAll()
        }
        return completed
    }

    fun stop() {
        running.set(false)
        releaseAll()
    }

    private fun releaseAll() {
        val existing = track
        track = null
        pendingClip = null
        if (existing != null) {
            runCatching { existing.stop() }
            runCatching { existing.release() }
        }
        val ext = extension
        extension = null
        if (ext != null) {
            runCatching { ext.release() }
        }
    }
}