package com.spatialcoach.soundarchitecture.audio

import kotlin.math.sqrt

/**
 * 把现有 36 带排成可走入的声音房子：低频地基、中频墙、高频屋顶。
 * 分组只读 [StageMapping.bandHzRange] 的几何中心频率，不改 mapping 常数，也不另做一把尺。
 *
 * 附近多面同时出声：本对象只提供三维实体摆放。应用仍只有一路 SpatialClipPlayer、
 * 一条 AudioTrack，不能把「附近多面同时出声」写成已达成的多路空间声。
 * 点选或走近可突出一带，带限声源绑在对应 Entity 上，距离/方位交给官方 OBJECT 模式；
 * 未加应用侧距离增益，也不是自研 HRTF。
 * 空间音频未头显验收。完成度 0。
 */
object HouseLayout {
    enum class Storey { FOUNDATION, WALL, ROOF }

    /** 仅用于把已有对数频带归入地基/墙/屋顶，不是新的 StageMapping 常数。 */
    const val FOUNDATION_MID_HZ = 400.0
    const val ROOF_MID_HZ = 2000.0

    const val HALF_X = 1.20f
    const val HALF_Z = 1.55f
    const val FOUNDATION_Y = 0.07f
    const val WALL_BASE_Y = 0.28f
    const val WALL_TOP_Y = 1.70f
    const val ROOF_Y = 1.92f
    const val PANEL_THICK = 0.08f
    const val FOUNDATION_THICK = 0.12f
    const val ROOF_THICK = 0.07f
    const val DOOR_WIDTH = 0.72f
    const val APPROACH_DISTANCE_M = 0.85f
    const val ENERGY_PULSE = 0.10f

    const val HOUSE_NOTE =
        "声音房子是软件布局接线：低频地基、中频墙、高频屋顶，不是一块只能点选的平面板。" +
            "一路对象音无法让附近多面同时出声；点选或走近可突出一带并做带限试听。" +
            "空间音频未头显验收。完成度 0。"

    const val DEFECT_PRACTICE_STATUS =
        "缺陷墙：练习模式不展示专业缺陷标记，也未另做专业分或品质等级。" +
            "现有分析没有可在练习模式诚实标出的缺陷频段。claimFixed 仍为 false。"

    const val DEFECT_EMPTY_STATUS =
        "缺陷墙：现有分析没有可诚实标出的缺陷频段（未另做裁波或能量集中等新诊断，未另做专业分或品质等级）。claimFixed 仍为 false。"

    const val DEFECT_CLICK_UNMAPPED_STATUS =
        "缺陷墙：已有实验室短脉冲残差证据，但无法诚实映射到某一频段墙面，保持空/不可用。不是已修好。claimFixed 仍为 false。"

    const val DEFECT_MARKED_STATUS =
        "缺陷墙：用专业模式已有校正预览的频段能量证据标出墙面（破损外观）。这是实验室预览证据，不是已修好，也不是专业分或星级。claimFixed 仍为 false。"

    fun midHz(index: Int): Double {
        val (lo, hi) = StageMapping.bandHzRange(index)
        return sqrt(lo * hi)
    }

    fun storeyForBand(index: Int): Storey {
        val mid = midHz(index)
        return when {
            mid < FOUNDATION_MID_HZ -> Storey.FOUNDATION
            mid < ROOF_MID_HZ -> Storey.WALL
            else -> Storey.ROOF
        }
    }

    enum class ThicknessAxis { X, Y, Z }

    data class BandPose(
        val index: Int,
        val storey: Storey,
        val x: Float,
        val y: Float,
        val z: Float,
        val sx: Float,
        val sy: Float,
        val sz: Float,
        val thicknessAxis: ThicknessAxis,
    )

    data class DefectWallState(
        val available: Boolean,
        val bandIndices: Set<Int>,
        val status: String,
        val claimFixed: Boolean = false,
    )

    private val poses: List<BandPose> by lazy { buildPoses() }

    fun poseForBand(index: Int): BandPose = poses[index.coerceIn(0, StageMapping.BANDS - 1)]

    fun allPoses(): List<BandPose> = poses

    fun nearestBandIndex(
        x: Float,
        y: Float,
        z: Float,
        maxDistance: Float = APPROACH_DISTANCE_M,
    ): Int? {
        var bestIndex: Int? = null
        var bestDistance = maxDistance
        for (pose in poses) {
            val dx = pose.x - x
            val dy = pose.y - y
            val dz = pose.z - z
            val distance = sqrt((dx * dx + dy * dy + dz * dz).toDouble()).toFloat()
            if (distance <= bestDistance) {
                bestDistance = distance
                bestIndex = pose.index
            }
        }
        return bestIndex
    }

    /**
     * 频谱能量只在构件厚度上做很小的起伏，不把房子重新拉成扇面高度条。
     */
    fun energyScale(
        pose: BandPose,
        energy: Float,
        grow: Float,
        showSpectrum: Boolean,
    ): Triple<Float, Float, Float> {
        val pulse = if (showSpectrum) {
            (energy.coerceIn(0f, 1f) * ENERGY_PULSE) * grow
        } else {
            0.02f * grow
        }
        var sx = pose.sx
        var sy = pose.sy
        var sz = pose.sz
        when (pose.thicknessAxis) {
            ThicknessAxis.X -> sx = (pose.sx + pulse).coerceAtLeast(0.04f)
            ThicknessAxis.Y -> sy = (pose.sy + pulse).coerceAtLeast(0.04f)
            ThicknessAxis.Z -> sz = (pose.sz + pulse).coerceAtLeast(0.04f)
        }
        return Triple(sx, sy, sz)
    }

    /**
     * 只用专业模式里已有且足够的校正预览频段证据。不新做专业分、星级或品质等级。
     * [DefectWallState.claimFixed] 恒为 false。练习模式或没有诚实信号时显空/不可用。
     */
    fun defectWallState(mode: ViewMode, session: CorrectionSession?): DefectWallState {
        if (!CorrectionModeGate.correctionVisible(mode)) {
            return DefectWallState(
                available = false,
                bandIndices = emptySet(),
                status = DEFECT_PRACTICE_STATUS,
                claimFixed = false,
            )
        }
        val evidence = session?.preview?.evidence
        if (evidence == null || !evidence.isSufficient) {
            return DefectWallState(
                available = false,
                bandIndices = emptySet(),
                status = DEFECT_EMPTY_STATUS,
                claimFixed = false,
            )
        }
        val bands = when (evidence.kind) {
            CorrectionEvidenceKind.BAND_ENERGY -> {
                val band = evidence.band
                if (band == null) emptySet() else CorrectionResidualOverlay.overlappingBandIndices(band).toSet()
            }
            CorrectionEvidenceKind.CLICK_RESIDUAL -> emptySet()
        }
        if (bands.isEmpty()) {
            val status = if (evidence.kind == CorrectionEvidenceKind.CLICK_RESIDUAL) {
                DEFECT_CLICK_UNMAPPED_STATUS
            } else {
                DEFECT_EMPTY_STATUS
            }
            return DefectWallState(
                available = false,
                bandIndices = emptySet(),
                status = status,
                claimFixed = false,
            )
        }
        return DefectWallState(
            available = true,
            bandIndices = bands,
            status = DEFECT_MARKED_STATUS,
            claimFixed = false,
        )
    }

    private fun buildPoses(): List<BandPose> {
        val foundation = ArrayList<Int>()
        val walls = ArrayList<Int>()
        val roof = ArrayList<Int>()
        for (i in 0 until StageMapping.BANDS) {
            when (storeyForBand(i)) {
                Storey.FOUNDATION -> foundation += i
                Storey.WALL -> walls += i
                Storey.ROOF -> roof += i
            }
        }
        val slots = arrayOfNulls<BandPose>(StageMapping.BANDS)
        placeFoundation(foundation, slots)
        placeWalls(walls, slots)
        placeRoof(roof, slots)
        return (0 until StageMapping.BANDS).map { index ->
            slots[index] ?: error("HouseLayout 未给第 $index 带安排位置")
        }
    }

    private fun placeFoundation(indices: List<Int>, slots: Array<BandPose?>) {
        // 13 块沿矩形外围做有厚度的地基板，中央留空可站入，不是一块平板。
        val tile = 0.50f
        val frontZs = -HALF_Z
        val backZ = HALF_Z
        val leftX = -HALF_X
        val rightX = HALF_X
        val spots = ArrayList<Triple<Float, Float, Pair<Float, Float>>>()
        // 前 4 块（含角）
        val frontXs = floatCenters(-HALF_X, HALF_X, 4)
        for (x in frontXs) spots += Triple(x, frontZs, tile to tile)
        // 后 3 块（含角）
        val backXs = floatCenters(-HALF_X, HALF_X, 3)
        for (x in backXs) spots += Triple(x, backZ, tile to tile)
        // 左右各 3 块，避开角落以免与前后重叠
        val sideZs = floatCenters(-HALF_Z + tile, HALF_Z - tile, 3)
        for (z in sideZs) {
            spots += Triple(leftX, z, tile to tile)
            spots += Triple(rightX, z, tile to tile)
        }
        require(spots.size == indices.size) { "地基块数 ${spots.size} 与频带 ${indices.size} 不一致" }
        indices.forEachIndexed { i, band ->
            val (x, z, size) = spots[i]
            slots[band] = BandPose(
                index = band,
                storey = Storey.FOUNDATION,
                x = x,
                y = FOUNDATION_Y,
                z = z,
                sx = size.first,
                sy = FOUNDATION_THICK,
                sz = size.second,
                thicknessAxis = ThicknessAxis.Y,
            )
        }
    }

    private fun placeWalls(indices: List<Int>, slots: Array<BandPose?>) {
        // 12 带：左/右/后各三块立板，正面两块加门楣，留出门洞，可走入。
        require(indices.size == 12) { "中频墙带数应为 12，实际 ${indices.size}" }
        val wallH = WALL_TOP_Y - WALL_BASE_Y
        val midY = (WALL_BASE_Y + WALL_TOP_Y) / 2f
        val sideLen = (2f * HALF_Z) / 3f
        val backLen = (2f * HALF_X) / 3f
        val spots = ArrayList<BandPose>()
        fun wall(index: Int, x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, axis: ThicknessAxis) {
            spots += BandPose(index, Storey.WALL, x, y, z, sx, sy, sz, axis)
        }
        val leftZs = floatCenters(-HALF_Z, HALF_Z, 3)
        val rightZs = floatCenters(-HALF_Z, HALF_Z, 3)
        val backXs = floatCenters(-HALF_X, HALF_X, 3)
        var k = 0
        for (z in leftZs) {
            wall(indices[k++], -HALF_X, midY, z, PANEL_THICK, wallH, sideLen * 0.92f, ThicknessAxis.X)
        }
        for (z in rightZs) {
            wall(indices[k++], HALF_X, midY, z, PANEL_THICK, wallH, sideLen * 0.92f, ThicknessAxis.X)
        }
        for (x in backXs) {
            wall(indices[k++], x, midY, HALF_Z, backLen * 0.92f, wallH, PANEL_THICK, ThicknessAxis.Z)
        }
        val doorHalf = DOOR_WIDTH / 2f
        val frontPanelW = (HALF_X - doorHalf)
        val frontLeftX = -doorHalf - frontPanelW / 2f
        val frontRightX = doorHalf + frontPanelW / 2f
        wall(indices[k++], frontLeftX, midY, -HALF_Z, frontPanelW * 0.92f, wallH, PANEL_THICK, ThicknessAxis.Z)
        wall(indices[k++], frontRightX, midY, -HALF_Z, frontPanelW * 0.92f, wallH, PANEL_THICK, ThicknessAxis.Z)
        val lintelH = 0.28f
        val lintelY = WALL_TOP_Y - lintelH / 2f
        wall(indices[k++], 0f, lintelY, -HALF_Z, DOOR_WIDTH + 0.16f, lintelH, PANEL_THICK, ThicknessAxis.Z)
        require(k == 12)
        for (pose in spots) slots[pose.index] = pose
    }

    private fun placeRoof(indices: List<Int>, slots: Array<BandPose?>) {
        // 4×3 网格去掉最靠近中央的一格做天窗，11 块顶板，不是一块整板。
        require(indices.size == 11) { "高频屋顶带数应为 11，实际 ${indices.size}" }
        val xs = floatCenters(-HALF_X, HALF_X, 4)
        val zs = floatCenters(-HALF_Z, HALF_Z, 3)
        val cells = ArrayList<Pair<Float, Float>>()
        for (z in zs) for (x in xs) cells += x to z
        val skip = cells.withIndex().minBy { (_, p) -> p.first * p.first + p.second * p.second }.index
        val used = cells.filterIndexed { i, _ -> i != skip }
        require(used.size == 11)
        val tileX = (2f * HALF_X) / 4f * 0.92f
        val tileZ = (2f * HALF_Z) / 3f * 0.92f
        indices.forEachIndexed { i, band ->
            val (x, z) = used[i]
            slots[band] = BandPose(
                index = band,
                storey = Storey.ROOF,
                x = x,
                y = ROOF_Y,
                z = z,
                sx = tileX,
                sy = ROOF_THICK,
                sz = tileZ,
                thicknessAxis = ThicknessAxis.Y,
            )
        }
    }

    private fun floatCenters(from: Float, to: Float, count: Int): List<Float> {
        require(count > 0)
        if (count == 1) return listOf((from + to) / 2f)
        val step = (to - from) / count
        return (0 until count).map { i -> from + step * (i + 0.5f) }
    }
}
