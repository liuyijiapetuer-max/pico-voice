package com.spatialcoach.soundarchitecture.audio

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 把已有的对齐与比较结果翻成学习者能直接用的大白话。
 *
 * 纪律：只重排已有的数字，不新增判定。
 * 缺音与多音不可判定时不给确定数字；不用排除错音后的平均值宣称整体改善。
 */
object PracticeVerdict {

    /** 偏得超过这个音分才算「有偏差」，低于它只算稳。 */
    const val NOTICEABLE_CENTS = 15.0

    /** 一遍的结论：准不准、稳不稳、哪个音有问题、下一步先修哪里。 */
    fun takeLines(alignment: TakeAlignment): List<String> {
        val lines = mutableListOf<String>()
        lines += scoreLine("音准", alignment.pitch)
        lines += scoreLine("节奏", alignment.rhythm)
        val coverage = alignment.coverage
        lines += if (coverage.countsDeterminate) {
            "对上 ${coverage.matchedSlots}/${coverage.referenceSlots} 个音　错音 ${coverage.wrongNotes}　" +
                "缺音 ${coverage.missing ?: 0}　多音 ${coverage.extra ?: 0}"
        } else {
            "对上 ${coverage.matchedSlots}/${coverage.referenceSlots} 个音；缺音与多音这次不可判定，不给确定数字"
        }
        for (line in problemLines(alignment)) lines += line
        lines += nextStep(alignment)
        return lines
    }

    /** 只列有问题的音：偏得多的、错音、缺音、多音。准的音不占地方。 */
    fun problemLines(alignment: TakeAlignment): List<String> {
        val out = mutableListOf<String>()
        for (item in alignment.items) {
            when (item.kind) {
                AlignmentKind.MATCH -> {
                    val cents = item.centsVsTarget ?: continue
                    if (abs(cents) >= NOTICEABLE_CENTS) {
                        val name = item.target?.noteName ?: "有一个音"
                        out += "$name ${dirCents(cents)} ${abs(cents).roundToInt()} 音分"
                    }
                }
                AlignmentKind.WRONG_NOTE -> {
                    val target = item.target?.noteName ?: "目标音"
                    val got = item.event?.noteName ?: "别的音"
                    out += "$target 奏成了 $got"
                }
                AlignmentKind.MISSING -> {
                    out += "${item.target?.noteName ?: "有一个音"} 没奏出来"
                }
                AlignmentKind.EXTRA -> {
                    out += "多出一个 ${item.event?.noteName ?: "音"}"
                }
                AlignmentKind.UNALIGNED -> Unit
            }
        }
        return out
    }

    /** 下一步只给一条：先修最严重的那处，别一次改一堆。 */
    private fun nextStep(alignment: TakeAlignment): String {
        val missing = alignment.items.count { it.kind == AlignmentKind.MISSING }
        val wrong = alignment.items.count { it.kind == AlignmentKind.WRONG_NOTE }
        if (missing > 0 || wrong > 0) {
            return "下一步：先把缺音和错音补上，再抠音分。"
        }
        val worst = alignment.items
            .filter { it.kind == AlignmentKind.MATCH }
            .mapNotNull { item -> item.centsVsTarget?.let { item to it } }
            .maxByOrNull { abs(it.second) }
        if (worst != null && abs(worst.second) >= NOTICEABLE_CENTS) {
            val name = worst.first.target?.noteName ?: "那一个音"
            return "下一步：先把 $name 修到位，它${dirCents(worst.second)} ${abs(worst.second).roundToInt()} 音分。"
        }
        return "下一步：这一遍基本对上了，再录一遍看差别。"
    }

    /** 两遍的结论：只报差值方向，不宣称整体改善。 */
    fun comparisonLines(comparison: TakeComparison): List<String> {
        if (!comparison.comparable) {
            return listOf(comparison.rejectedReason ?: "这两遍不能比较。")
        }
        val a = comparison.takeA ?: return listOf("缺少第一遍。")
        val b = comparison.takeB ?: return listOf("缺少第二遍。")
        val lines = mutableListOf<String>()
        lines += "第一遍：${brief(a)}"
        lines += "第二遍：${brief(b)}"
        lines += "差别：${delta(a, b)}"
        lines += when (comparison.verdict) {
            ImprovementVerdict.SPECIFIC_EVIDENCE ->
                "结论：有明确证据说明第二遍在这几点上更准，只限上面点名的音。"
            ImprovementVerdict.WORSENED ->
                "结论：第二遍反而更差，先按差别里点出的那处改。"
            ImprovementVerdict.MIXED ->
                "结论：有的音变好，有的变差，得一条一条修。"
            ImprovementVerdict.INCONCLUSIVE_LOW_COVERAGE ->
                "结论：对上的音太少，说不上更好，先多录几个音。"
            ImprovementVerdict.INCONCLUSIVE_INDETERMINATE_COUNTS ->
                "结论：缺音与多音这次不可判定，不能下结论。"
            ImprovementVerdict.INCONCLUSIVE, null ->
                "结论：证据不足，不能说第二遍更好。"
        }
        return lines
    }

    /** 一遍的短摘要，给两遍并排看用。 */
    fun brief(alignment: TakeAlignment): String {
        val pitch = alignment.pitch
        val rhythm = alignment.rhythm
        val pitchText = if (pitch == null || pitch.count == 0) {
            "音准无样本"
        } else {
            "音准平均偏差 ${pitch.meanAbs.roundToInt()} ${pitch.unit}"
        }
        val rhythmText = if (rhythm == null || rhythm.count == 0) {
            "节奏无样本"
        } else {
            "节奏平均偏差 ${rhythm.meanAbs.roundToInt()} ${rhythm.unit}"
        }
        return "$pitchText　$rhythmText　对上 ${alignment.coverage.matchedSlots}/${alignment.coverage.referenceSlots} 个音"
    }

    /** 两遍之间的差值方向。只说方向和幅度，不说「整体提升」。 */
    private fun delta(a: TakeAlignment, b: TakeAlignment): String {
        val parts = mutableListOf<String>()
        parts += deltaPart("音准", a.pitch, b.pitch)
        parts += deltaPart("节奏", a.rhythm, b.rhythm)
        return parts.joinToString("　")
    }

    private fun deltaPart(label: String, a: Subscore?, b: Subscore?): String {
        if (a == null || b == null || a.count == 0 || b.count == 0) return "$label 无可比样本"
        val diff = b.meanAbs - a.meanAbs
        val magnitude = abs(diff).roundToInt()
        val unit = b.unit
        return when {
            magnitude < 1 -> "$label 平均偏差基本没变（${a.meanAbs.roundToInt()} $unit）"
            diff < 0 -> "$label 平均偏差小了 $magnitude $unit"
            else -> "$label 平均偏差大了 $magnitude $unit"
        }
    }

    private fun scoreLine(label: String, score: Subscore?): String =
        if (score == null || score.count == 0) {
            "$label：没有可计入的样本"
        } else {
            "$label：平均偏差 ${score.meanAbs.roundToInt()} ${score.unit}（${score.count} 个音）"
        }

    private fun dirCents(cents: Double): String = if (cents > 0) "偏高" else "偏低"
}
