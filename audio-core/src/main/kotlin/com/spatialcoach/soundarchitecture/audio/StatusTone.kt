package com.spatialcoach.soundarchitecture.audio

/**
 * 练习窗状态文案的严重度。纯 JVM 分类，不引用 Compose Color。
 * 匹配 [LiveCapturePhase.FAILED]、[LiveCaptureState.lastFailure] 和
 * [EvaluationPolicy] 常量，不用「失败」子串做模糊判断。
 */
enum class StatusTone {
    ALERT,
    WARN,
    NEUTRAL,
    OK,
    ;

    companion object {
        const val UNCONFIRMED_CAPTURE_REJECTED = "未确认固定练习谱，已拒绝开始采集。"
        const val AUDITION_UNAVAILABLE_FALLBACK = "无法试听。"
        const val COMPARISON_UNAVAILABLE_FALLBACK = "不能比较"
        private const val SOURCE_MISMATCH_REJECTED =
            "采集结果来源与当前路线不一致，已拒绝写入。未改用未标明的预录冒充实时。"
        private const val UNCONFIRMED_WRITE_REJECTED = "参考未确认，已拒绝写入，没有恢复旧的成功结果。"
        private const val INVALID_USER_FILE_REJECTED = "拒绝写入：不是已确认参考的用户录音文件。没有恢复旧的成功结果。"
        const val CORRECTION_LOAD_FIXTURE_FIRST = "请先加载实验室夹具。"
        const val CORRECTION_INVALID_SEGMENT = "句段时间范围无效，未改音频。"
        const val CORRECTION_NO_WET_AUDITION = "还没有可试听的湿声。请先生成预览。"
        const val CUE_NO_STABLE_PITCH = "听不到稳定音高"
        const val CUE_STABLE_KEEP_SENTENCE = "音准稳定，保持住。"

        fun classify(
            message: String?,
            live: LiveCaptureState? = null,
            isRejectedReason: Boolean = false,
            auditionAvailable: Boolean? = null,
        ): StatusTone {
            val text = message.orEmpty()
            if (isRejectedReason && text.isNotBlank()) return ALERT
            if (auditionAvailable == false) return ALERT
            if (live != null && isLiveFailure(text, live)) return ALERT
            if (isAlertText(text)) return ALERT
            if (isWarnText(text)) return WARN
            if (isNeutralText(text)) return NEUTRAL
            if (isSuccessText(text)) return OK
            return NEUTRAL
        }

        fun classifyRejectedReason(reason: String?): StatusTone =
            classify(reason?.ifBlank { COMPARISON_UNAVAILABLE_FALLBACK } ?: COMPARISON_UNAVAILABLE_FALLBACK, isRejectedReason = true)

        fun classifyAudition(plan: OverlayAuditionPlan, message: String? = plan.reason ?: AUDITION_UNAVAILABLE_FALLBACK): StatusTone =
            classify(message, auditionAvailable = plan.available)

        fun classifyLive(state: LiveCaptureState): StatusTone =
            classify(state.status, live = state)

        /**
         * 练习提示句上色：只按 [PracticeCue.pitchLabel] 的既定形态和稳定句全文分类，
         * 不改 sentence 文字，也不对 sentence / 「失败」做子串模糊匹配。
         * 仅 [CUE_STABLE_KEEP_SENTENCE] 可为 OK；偏高、偏低、听不到稳定音高都不是 Good。
         */
        fun classifyCue(cue: PracticeCue): StatusTone {
            if (cue.sentence == CUE_STABLE_KEEP_SENTENCE) return OK
            if (cue.pitchLabel == CUE_NO_STABLE_PITCH) return WARN
            if (cue.pitchLabel.startsWith("偏高约 ") || cue.pitchLabel.startsWith("偏低约 ")) return WARN
            if (cue.pitchLabel.startsWith("音准稳定（") && cue.pitchLabel.endsWith("）")) return NEUTRAL
            return NEUTRAL
        }

        private fun isLiveFailure(text: String, live: LiveCaptureState): Boolean {
            if (live.phase != LiveCapturePhase.FAILED && live.lastFailure == null) return false
            return text == live.status || (live.lastFailure != null && text == live.lastFailure)
        }

        private fun isAlertText(text: String): Boolean {
            if (text.isEmpty()) return false
            if (text == EvaluationPolicy.PERMISSION_DENIED) return true
            if (text == EvaluationPolicy.DEVICE_MISSING) return true
            if (text == EvaluationPolicy.MIDI_NO_NOTES) return true
            if (text == EvaluationPolicy.MIC_NO_AUDIO) return true
            if (text.startsWith(EvaluationPolicy.IMPORT_FAILED_PREFIX)) return true
            if (text == UNCONFIRMED_CAPTURE_REJECTED) return true
            if (text == SOURCE_MISMATCH_REJECTED) return true
            if (text == UNCONFIRMED_WRITE_REJECTED) return true
            if (text == INVALID_USER_FILE_REJECTED) return true
            if (text == UserTakeFactory.bindRejected(false, PracticeFragments.REFERENCE_V1)) return true
            if (text in unavailableAuditionReasons) return true
            if (text in comparisonRejectedReasons) return true
            if (text.endsWith("不能比较。") || text == COMPARISON_UNAVAILABLE_FALLBACK) return true
            return false
        }

        private fun isNeutralText(text: String): Boolean {
            if (text == "尚未导入用户演奏") return true
            if (text == "尚未加载实验室夹具") return true
            if (text == "尚未开始实时采集。默认启动仍是文件回放。") return true
            if (text == "未选中构件。音分或毫秒只在选中后展开。") return true
            if (EvaluationPolicy.PRERECORDED_BANNER in text) return true
            if (text.startsWith("正在试听")) return true
            if (text.startsWith("已听完参考片段") || text.startsWith("已听完实际对照片段")) return true
            if (text.startsWith("正在播放") || text.startsWith("已播放")) return true
            if (text.startsWith("正在进行麦克风单音采集") || text.startsWith("正在进行 MIDI 采集")) return true
            if (text.startsWith("正在导入")) return true
            if (text.startsWith("已恢复舞台演示回放")) return true
            if (text.startsWith("已切换到")) return true
            return false
        }

        private fun isSuccessText(text: String): Boolean {
            if (text.startsWith("已完成麦克风单音采集") || text.startsWith("已完成MIDI 采集") || text.startsWith("已完成实时采集")) return true
            if (text.startsWith("已导入" + ImportSlot.FIRST.label + "：") || text.startsWith("已导入" + ImportSlot.RETAKE.label + "：")) return true
            if (text.startsWith("已按确认的固定练习谱") && "比较用户第一遍与重奏" in text) return true
            if (text.startsWith("已确认这是固定练习谱") && text.endsWith("的演奏，可以导入。")) return true
            if (text.startsWith("参考线框")) return true
            if (text.startsWith("演奏 ") || text.startsWith("按键 ")) return true
            if (text.startsWith("前次轮廓")) return true
            if ("漏音" in text && "此处为空缺" in text) return true
            if (EvaluationPolicy.UNKNOWN_LABEL in text && EvaluationPolicy.LOW_CONFIDENCE_HINT in text) return true
            return false
        }

        private fun isWarnText(text: String): Boolean {
            if (text == EvaluationPolicy.CAPTURE_BUSY) return true
            if (text == EvaluationPolicy.CAPTURE_CANCELLED) return true
            if (text.startsWith("试听被打断。")) return true
            if (text.startsWith("示范播放被打断。")) return true
            if (text.startsWith("已取消选择文件")) return true
            if (text == CORRECTION_LOAD_FIXTURE_FIRST) return true
            if (text == CORRECTION_INVALID_SEGMENT) return true
            if (text == CORRECTION_NO_WET_AUDITION) return true
            return false
        }

        private val unavailableAuditionReasons = setOf(
            "请先用控制器射线选中一个构件，再试听参考或实际。",
            "该处是漏音空缺，没有可试听的实际演奏片段。",
            "该音标记为「未知」，不提供确定的实际片段试听。",
            "没有对应的参考音符。",
            "MIDI 事件没有声学录音，不能用合成音色冒充实际演奏。可试听参考音符。",
            "用户导入未保留原音频切片，无法试听实际演奏，仅可试听参考。",
            "用户导入原音频切片窗口无效或越界，无法试听实际演奏。未改用合成音色冒充实际录音。",
            "这次麦克风采集没有保留原音频切片，无法试听实际演奏，仅可试听参考。未改用合成音色冒充实际录音。",
            "这次麦克风采集的原音频切片窗口无效或越界，无法试听实际演奏。未改用合成音色冒充实际录音。",
            "没有保留该音的实际音频切片。用户导入的 WAV 若未带原切片，只能试听参考；内置示范可按分析音高合成对照片段，但仍是预录，不是实时。",
            AUDITION_UNAVAILABLE_FALLBACK,
        )

        private val comparisonRejectedReasons = setOf(
            "未确认固定练习谱，不能比较。",
            "需要先导入用户的第一遍和重奏（录音文件），才能比较。内置示范不能代替。",
            "未确认两遍都是固定练习谱 " + PracticeFragments.ID_V1 + " 的演奏，不能比较。",
            "当前只支持固定练习谱 " + PracticeFragments.ID_V1 + "（四拍 A4–C5–G4–E4），不支持其他曲目。",
            "固定练习谱只支持既定四拍目标表，不支持其他曲目或改谱。",
            "节拍参考不同，不能比较。",
            "目标表不同，不能比较。",
        )
    }
}
