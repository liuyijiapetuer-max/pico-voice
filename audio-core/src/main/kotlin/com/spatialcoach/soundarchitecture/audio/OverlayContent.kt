package com.spatialcoach.soundarchitecture.audio

/**
 * 叠合与「试听实际」应对准哪一遍。
 * 实时采集不写入用户导入槽，但最近一次成功的实时采集必须能盖过先前导入，
 * 否则练习窗会把旧 WAV 或示范合成误当成刚录下的实际演奏。
 */
enum class OverlayContentKind {
    USER_IMPORT,
    LIVE_CAPTURE,
    DEMO,
}

data class OverlayContentChoice(
    val kind: OverlayContentKind,
    val current: TakeAlignment?,
    val previous: TakeAlignment?,
    val source: InputSource,
)

object OverlayContent {
    fun choose(
        preferred: OverlayContentKind,
        userCurrent: TakeAlignment? = null,
        userPrevious: TakeAlignment? = null,
        liveCurrent: TakeAlignment? = null,
        livePrevious: TakeAlignment? = null,
        demoCurrent: TakeAlignment? = null,
        demoPrevious: TakeAlignment? = null,
    ): OverlayContentChoice {
        fun fromLive(): OverlayContentChoice? = liveCurrent?.let {
            OverlayContentChoice(OverlayContentKind.LIVE_CAPTURE, it, livePrevious, it.take.source)
        }
        fun fromUser(): OverlayContentChoice? = userCurrent?.let {
            OverlayContentChoice(OverlayContentKind.USER_IMPORT, it, userPrevious, it.take.source)
        }
        fun fromDemo(): OverlayContentChoice = OverlayContentChoice(
            kind = OverlayContentKind.DEMO,
            current = demoCurrent,
            previous = demoPrevious,
            source = demoCurrent?.take?.source ?: InputSource.FILE_SYNTHETIC,
        )
        return when (preferred) {
            OverlayContentKind.DEMO -> fromDemo()
            OverlayContentKind.LIVE_CAPTURE -> fromLive() ?: fromUser() ?: fromDemo()
            OverlayContentKind.USER_IMPORT -> fromUser() ?: fromLive() ?: fromDemo()
        }
    }
}
