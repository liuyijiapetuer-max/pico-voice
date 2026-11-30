package com.spatialcoach.soundarchitecture.audio

import kotlin.math.cos
import kotlin.math.sin

/**
 * 专业模式实验室预览的处理前/预览后残差示意（纯几何）。
 * 仅在 [CorrectionModeGate.correctionVisible] 且已有 [CorrectionSession.preview] 时产出可画标记。
 * 使用 [StageMapping] 同一套尺与扇面常数，不接新算子，claimFixed 恒为 false。
 */
enum class CorrectionResidualRole {
    BEFORE,
    AFTER,
}

data class CorrectionResidualMark(
    val id: String,
    val role: CorrectionResidualRole,
    val x: Float,
    val y: Float,
    val z: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val label: String,
)

data class CorrectionResidualScene(
    val visible: Boolean,
    val marks: List<CorrectionResidualMark> = emptyList(),
    val claimFixed: Boolean = false,
    val note: String,
    val operatorDescription: String? = null,
    val evidenceKind: CorrectionEvidenceKind? = null,
    val drySourceName: String? = null,
    val wetSourceName: String? = null,
    val dryClip: PcmClip? = null,
    val wetClip: PcmClip? = null,
)

object CorrectionResidualOverlay {
    const val FAN_RADIUS = 0.85f
    const val MARK_Z_BIAS = 0.04f

    fun layout(mode: ViewMode, session: CorrectionSession?): CorrectionResidualScene {
        if (!CorrectionModeGate.correctionVisible(mode)) {
            return empty(CorrectionText.PRACTICE_HIDES_CORRECTION)
        }
        val preview = session?.preview
        if (preview == null) {
            return empty("专业模式修音证据：尚未生成预览。频谱仍显示当前回放。")
        }
        if (preview.status != CorrectionStatus.PREVIEW || preview.wet == null || preview.evidence == null) {
            return empty(
                note = preview.rejectReason ?: CorrectionPreview.claimLine(preview),
                dry = preview.dry,
                wet = preview.wet,
                operator = preview.operatorDescription,
            )
        }
        val evidence = preview.evidence
        if (!evidence.isSufficient) {
            return empty(
                note = CorrectionPreview.claimLine(preview),
                dry = preview.dry,
                wet = preview.wet,
                operator = preview.operatorDescription,
                kind = evidence.kind,
            )
        }
        val marks = when (evidence.kind) {
            CorrectionEvidenceKind.BAND_ENERGY -> bandMarks(evidence)
            CorrectionEvidenceKind.CLICK_RESIDUAL -> clickMarks(evidence)
        }
        return CorrectionResidualScene(
            visible = marks.isNotEmpty(),
            marks = marks,
            claimFixed = false,
            note = CorrectionPreview.claimLine(preview),
            operatorDescription = preview.operatorDescription,
            evidenceKind = evidence.kind,
            drySourceName = preview.dry.sourceName,
            wetSourceName = preview.wet.sourceName,
            dryClip = preview.dry,
            wetClip = preview.wet,
        )
    }

    private fun empty(
        note: String,
        dry: PcmClip? = null,
        wet: PcmClip? = null,
        operator: String? = null,
        kind: CorrectionEvidenceKind? = null,
    ): CorrectionResidualScene = CorrectionResidualScene(
        visible = false,
        marks = emptyList(),
        claimFixed = false,
        note = note,
        operatorDescription = operator,
        evidenceKind = kind,
        drySourceName = dry?.sourceName,
        wetSourceName = wet?.sourceName,
        dryClip = dry,
        wetClip = wet,
    )

    private fun bandMarks(evidence: CorrectionEvidence): List<CorrectionResidualMark> {
        val band = evidence.band ?: return emptyList()
        val indices = overlappingBandIndices(band)
        if (indices.isEmpty()) return emptyList()
        val mid = indices[indices.size / 2]
        val (x, z) = fanXZ(mid)
        val beforeH = heightFromEnergy(evidence.dryBandRms)
        val afterH = heightFromEnergy(evidence.wetBandRms)
        return listOf(
            CorrectionResidualMark(
                id = "SaCorrectionBeforeBand",
                role = CorrectionResidualRole.BEFORE,
                x = x - 0.05f,
                y = StageMapping.FLOOR_Y + beforeH / 2f,
                z = z,
                sx = 0.07f,
                sy = beforeH,
                sz = 0.07f,
                label = "处理前 · 目标频段能量",
            ),
            CorrectionResidualMark(
                id = "SaCorrectionAfterBand",
                role = CorrectionResidualRole.AFTER,
                x = x + 0.05f,
                y = StageMapping.FLOOR_Y + afterH / 2f,
                z = z + MARK_Z_BIAS,
                sx = 0.07f,
                sy = afterH,
                sz = 0.07f,
                label = "预览后 · 目标频段能量（不是已修好）",
            ),
        )
    }

    private fun clickMarks(evidence: CorrectionEvidence): List<CorrectionResidualMark> {
        val beforeH = heightFromEnergy(evidence.dryClickEnergy)
        val afterH = heightFromEnergy(evidence.wetClickEnergy)
        val yBase = StageMapping.FLOOR_Y + StageMapping.Y_BASE
        return listOf(
            CorrectionResidualMark(
                id = "SaCorrectionBeforeClick",
                role = CorrectionResidualRole.BEFORE,
                x = -0.12f,
                y = yBase + beforeH / 2f,
                z = StageMapping.RULER_Z + 0.08f,
                sx = 0.04f,
                sy = beforeH,
                sz = 0.04f,
                label = "处理前 · 短脉冲残差",
            ),
            CorrectionResidualMark(
                id = "SaCorrectionAfterClick",
                role = CorrectionResidualRole.AFTER,
                x = 0.12f,
                y = yBase + afterH / 2f,
                z = StageMapping.RULER_Z + 0.08f,
                sx = 0.04f,
                sy = afterH,
                sz = 0.04f,
                label = "预览后 · 短脉冲残差（不是已修好）",
            ),
        )
    }

    fun overlappingBandIndices(band: FrequencyBand): List<Int> {
        val out = ArrayList<Int>()
        for (i in 0 until StageMapping.BANDS) {
            val (lo, hi) = StageMapping.bandHzRange(i)
            if (hi > band.lowHz && lo < band.highHz) out += i
        }
        if (out.isNotEmpty()) return out
        // 实验室 40–80 Hz 干扰恰好落在扇面下限 80 Hz 上，钉在第 0 带，不另建坐标。
        if (band.highHz <= StageMapping.BAND_MIN_HZ) return listOf(0)
        if (band.lowHz >= StageMapping.BAND_MAX_HZ) return listOf(StageMapping.BANDS - 1)
        return emptyList()
    }

    fun fanXZ(index: Int, radius: Float = FAN_RADIUS): Pair<Float, Float> {
        val angleDeg = StageMapping.startDeg() + (index + 0.5f) * StageMapping.stepDeg()
        val rad = Math.toRadians(angleDeg.toDouble())
        val x = (sin(rad) * radius).toFloat()
        val z = (-cos(rad) * radius).toFloat()
        return x to z
    }

    fun heightFromEnergy(energy: Double): Float {
        val t = (energy * 8.0).coerceIn(0.0, 1.0).toFloat()
        return (0.08f + t * 0.9f).coerceIn(0.05f, 1.0f)
    }
}
