package com.spatialcoach.soundarchitecture.stage

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.spatialcoach.soundarchitecture.audio.AnalysisFrame
import com.spatialcoach.soundarchitecture.audio.CorrectionResidualOverlay
import com.spatialcoach.soundarchitecture.audio.CorrectionResidualScene
import com.spatialcoach.soundarchitecture.audio.CorrectionSession
import com.spatialcoach.soundarchitecture.audio.HouseLayout
import com.spatialcoach.soundarchitecture.audio.InteractionProbe
import com.spatialcoach.soundarchitecture.audio.StageMapping
import com.spatialcoach.soundarchitecture.audio.Tuning
import com.spatialcoach.soundarchitecture.audio.ViewMode
import kotlinx.coroutines.yield
import kotlin.math.abs

/**
 * 主舞台上的空间可视化：现有 36 带按同一把 [StageMapping] 尺排成可走入的声音房子
 * （低频地基、中频墙、高频屋顶），中央一条音高尺，练习叠合仍留在这栋房子里。
 * 不是一块只能点选的平面板，也不是 24 柱回放或灯光秀。
 *
 * 一带对应一个已有 [SaBand_] Entity。带限试听仍走同一路 SpatialClipPlayer，
 * 绑到该实体上由官方 OBJECT 模式做距离/方位；未加应用侧距离增益，不是自研 HRTF。
 * 一路 AudioTrack 无法让附近多面同时出声，本布局不把多路空间声写成已达成。
 * [updateWedges] 不按 probe 着色。空间音频未头显验收。完成度 0。
 */
class SoundField {

    val root: Entity = Entity().apply { setName("SoundFieldRoot") }

    private var overlay: OverlayTrack? = null

    suspend fun mountOverlay() {
        finishInteraction()
        if (overlay == null) {
            overlay = OverlayTrack.create(root)
            yield()
        }
    }

    private val wedges: List<ModelEntity>
    private val bandMaterials: List<UnlitMaterial>
    var picked: HouseLayout.Storey?
        get() = StageCue.picked
        set(value) {
            StageCue.picked = value
        }

    private val solidColors: Map<HouseLayout.Storey, Int>
    private val pickedColors: Map<HouseLayout.Storey, Int> = mapOf(
        HouseLayout.Storey.FOUNDATION to StagePalette.PICK_FOUNDATION,
        HouseLayout.Storey.WALL to StagePalette.PICK_WALL,
        HouseLayout.Storey.ROOF to StagePalette.PICK_ROOF,
    )
    private val targetMarker: ModelEntity
    private val currentMarker: ModelEntity
    private val ruler: ModelEntity
    private val ticks: List<ModelEntity>
    private val errorStem: ModelEntity
    private val floor: ModelEntity
    private val probeMarker: ModelEntity
    private val fanProbe: ModelEntity
    private val rulerHit: ModelEntity
    private val correctionMarks: List<ModelEntity>
    private val pickPlates: Map<HouseLayout.Storey, ModelEntity>
    private val plateMaterials: Map<HouseLayout.Storey, UnlitMaterial>
    private val plateIdleColors: Map<HouseLayout.Storey, Int>
    private val plateLitColors: Map<HouseLayout.Storey, Int>

    init {
        val boxModel = SoundMeshes.unitBox()
        val boxRes = MeshResource.createWithMeshModel(
            model = boxModel,
            bounds = SoundMeshes.boundsOf(boxModel.positions),
            name = "SaHouseBand",
        )
        // 色值沿用本文件已有舞台色，不为缺陷墙另发明主题色。
        solidColors = mapOf(
            HouseLayout.Storey.FOUNDATION to StagePalette.SOLID_FOUNDATION,
            HouseLayout.Storey.WALL to StagePalette.SOLID_WALL,
            HouseLayout.Storey.ROOF to StagePalette.SOLID_ROOF,
        )
        val materials = ArrayList<UnlitMaterial>(BANDS)
        wedges = (0 until BANDS).map { i ->
            val storey = HouseLayout.storeyForBand(i)
            val mat = UnlitMaterial.create().apply {
                setBaseColorTexture(SolidTextures.white())
                setBaseColor(SolidTextures.color4(solidColors.getValue(storey)))
            }
            materials += mat
            val pose = HouseLayout.poseForBand(i)
            ModelEntity(boxRes, mat).apply {
                setName("SaBand_$i")
                components[TransformComponent::class.java]?.apply {
                    setEulerAngles(EulerAngles(pitch = 0f, yaw = 0f, roll = 0f))
                    setScaleVector(Vector3(pose.sx, pose.sy, pose.sz))
                    setPosition(Vector3(pose.x, pose.y, pose.z))
                }
                root.addChild(this)
            }
        }
        bandMaterials = materials

        val rodModel = SoundMeshes.unitRod()
        val rodRes = MeshResource.createWithMeshModel(
            model = rodModel,
            bounds = SoundMeshes.boundsOf(rodModel.positions),
            name = "SaRod",
        )
        val rodMat = UnlitMaterial.create().apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.ROD))
        }
        ruler = ModelEntity(rodRes, rodMat).apply {
            setName("SaPitchRuler")
            components[TransformComponent::class.java]?.apply {
                setPosition(Vector3(0f, FLOOR_Y, RULER_Z))
                setScaleVector(Vector3(0.03f, RULER_HEIGHT, 0.03f))
            }
            root.addChild(this)
        }

        ticks = listOf(48, 60, 69, 72, 84).map { midi ->
            ModelEntity(rodRes, rodMat).apply {
                setName("SaTick_$midi")
                components[TransformComponent::class.java]?.apply {
                    setPosition(Vector3(0f, pitchY(midi.toDouble()), RULER_Z))
                    setScaleVector(Vector3(0.16f, 0.02f, 0.02f))
                }
                root.addChild(this)
            }
        }

        val targetMat = UnlitMaterial.create().apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.TARGET))
        }
        val currentMat = UnlitMaterial.create().apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.CURRENT))
        }
        val sphere = MeshResource.createSphere(0.07f)
        targetMarker = ModelEntity(sphere, targetMat).apply {
            setName("SaTargetPitch")
            components[TransformComponent::class.java]?.setPosition(Vector3(0f, pitchY(69.0), RULER_Z))
            root.addChild(this)
        }
        currentMarker = ModelEntity(sphere, currentMat).apply {
            setName("SaCurrentPitch")
            components[TransformComponent::class.java]?.setPosition(Vector3(0f, pitchY(69.0), RULER_Z))
            root.addChild(this)
        }

        val stemMat = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.ERROR_STEM))
            setCullingMode(MaterialCullingMode.NONE)
            setOpacity(0.85f)
        }
        errorStem = ModelEntity(rodRes, stemMat).apply {
            setName("SaPitchError")
            components[TransformComponent::class.java]?.setScaleVector(Vector3(0.02f, 0.01f, 0.02f))
            root.addChild(this)
        }

        val disc = SoundMeshes.disc(2.4f)
        val floorMat = UnlitMaterial.create().apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.FLOOR))
        }
        floor = ModelEntity(
            MeshResource.createWithMeshModel(
                model = disc,
                bounds = SoundMeshes.boundsOf(disc.positions),
                name = "SaFloor",
            ),
            floorMat,
        ).apply {
            setName("SaFloor")
            components[TransformComponent::class.java]?.setPosition(Vector3(0f, FLOOR_Y, 0f))
        }

        // 门洞外挡一层，避免一眼只看见模拟器客厅。
        val backdropMat = UnlitMaterial.create().apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.BACKDROP))
        }
        ModelEntity(boxRes, backdropMat).apply {
            setName("SaBackdrop")
            components[TransformComponent::class.java]?.apply {
                setPosition(Vector3(0f, 1.15f, -HouseLayout.HALF_Z - 0.28f))
                setScaleVector(Vector3(3.2f, 2.6f, 0.08f))
            }
            root.addChild(this)
        }

        // 层牌在音高尺左侧，竖向间距 0.60，牌高固定 0.28。名字不画在贴图上。
        val plateZ = -1.42f
        val columnX = -0.78f
        plateIdleColors = mapOf(
            HouseLayout.Storey.FOUNDATION to StagePalette.PICK_FOUNDATION,
            HouseLayout.Storey.WALL to StagePalette.PICK_WALL,
            HouseLayout.Storey.ROOF to StagePalette.PICK_ROOF,
        )
        plateLitColors = mapOf(
            HouseLayout.Storey.FOUNDATION to StagePalette.PLATE_LIT_FOUNDATION,
            HouseLayout.Storey.WALL to StagePalette.PLATE_LIT_WALL,
            HouseLayout.Storey.ROOF to StagePalette.PLATE_LIT_ROOF,
        )
        val plateOrder = listOf(
            HouseLayout.Storey.FOUNDATION,
            HouseLayout.Storey.WALL,
            HouseLayout.Storey.ROOF,
        )
        val plateY0 = 0.34f
        val plateMats = HashMap<HouseLayout.Storey, UnlitMaterial>()
        pickPlates = plateOrder.mapIndexed { index, storey ->
            val mat = UnlitMaterial.create().apply {
                setBaseColorTexture(SolidTextures.white())
                setBaseColor(SolidTextures.color4(plateIdleColors.getValue(storey)))
                setCullingMode(MaterialCullingMode.NONE)
            }
            plateMats[storey] = mat
            storey to ModelEntity(boxRes, mat).apply {
                setName("SaPick_${storey.name}")
                components[TransformComponent::class.java]?.apply {
                    setPosition(Vector3(columnX, plateY0 + index * PLATE_GAP, plateZ))
                    setScaleVector(Vector3(PLATE_WIDTH, PLATE_HEIGHT, PLATE_DEPTH))
                }
                root.addChild(this)
            }
        }.toMap()
        plateMaterials = plateMats

        val probeMat = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.PROBE))
            setCullingMode(MaterialCullingMode.NONE)
            setOpacity(0.9f)
        }
        probeMarker = ModelEntity(sphere, probeMat).apply {
            setName("SaProbePitch")
            components[TransformComponent::class.java]?.apply {
                setPosition(Vector3(0f, pitchY(69.0), RULER_Z))
                setScaleVector(Vector3(0.01f, 0.01f, 0.01f))
            }
            root.addChild(this)
        }

        val fanMat = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.FAN))
            setCullingMode(MaterialCullingMode.NONE)
            setOpacity(0.9f)
        }
        fanProbe = ModelEntity(sphere, fanMat).apply {
            setName("SaFanProbe")
            components[TransformComponent::class.java]?.apply {
                setPosition(Vector3(0f, FLOOR_Y + 0.28f, 0f))
                setScaleVector(Vector3(0.01f, 0.01f, 0.01f))
            }
            root.addChild(this)
        }

        val hitMat = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.RULER_HIT))
            setCullingMode(MaterialCullingMode.NONE)
            setOpacity(0.04f)
        }
        rulerHit = ModelEntity(rodRes, hitMat).apply {
            setName("SaPitchRulerHit")
            components[TransformComponent::class.java]?.apply {
                setPosition(Vector3(0f, FLOOR_Y + StageMapping.Y_BASE + StageMapping.Y_SPAN / 2f, RULER_Z))
                setScaleVector(Vector3(0.28f, StageMapping.Y_SPAN + 0.2f, 0.12f))
            }
            root.addChild(this)
        }

        val corrMatBefore = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.CORRECTION_BEFORE))
            setCullingMode(MaterialCullingMode.NONE)
            setOpacity(0.75f)
        }
        val corrMatAfter = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
            setBaseColorTexture(SolidTextures.white())
            setBaseColor(SolidTextures.color4(StagePalette.CORRECTION_AFTER))
            setCullingMode(MaterialCullingMode.NONE)
            setOpacity(0.8f)
        }
        val corrBox = SoundMeshes.unitBox()
        val corrRes = MeshResource.createWithMeshModel(
            model = corrBox,
            bounds = SoundMeshes.boundsOf(corrBox.positions),
            name = "SaCorrectionResidual",
        )
        correctionMarks = (0 until CORRECTION_MARK_POOL).map { index ->
            val mat = if (index % 2 == 0) corrMatBefore else corrMatAfter
            ModelEntity(corrRes, mat).apply {
                setName("SaCorrectionHidden_$index")
                components[TransformComponent::class.java]?.setScaleVector(Vector3(0.001f, 0.001f, 0.001f))
                root.addChild(this)
            }
        }

    }

    val floorEntity: Entity get() = floor

    fun apply(
        frame: AnalysisFrame,
        mode: ViewMode,
        probe: InteractionProbe?,
        following: Boolean,
        approachBandIndex: Int? = null,
    ) {
        val grow = dynamicsScale(frame.dbfs)
        updateWedges(frame, mode, grow)
        refreshPickPlates()
        updatePitch(frame, probe, following)
        updateProbeMarker(probe, following)
        updateFanProbe(probe, approachBandIndex)
    }

    fun applyCorrection(mode: ViewMode, session: CorrectionSession?) {
        val scene = CorrectionResidualOverlay.layout(mode, session)
        applyCorrectionScene(scene)
    }

    fun applyCorrectionScene(scene: CorrectionResidualScene) {
        for (entity in correctionMarks) {
            entity.components[TransformComponent::class.java]?.setScaleVector(Vector3(0.001f, 0.001f, 0.001f))
            if (entity.getName()?.startsWith("SaCorrection") == true) {
                entity.setName("SaCorrectionHidden")
            }
        }
        if (!scene.visible || scene.claimFixed) return
        scene.marks.forEachIndexed { index, mark ->
            if (index >= correctionMarks.size) return@forEachIndexed
            val entity = correctionMarks[index]
            entity.setName(mark.id)
            entity.components[TransformComponent::class.java]?.apply {
                setPosition(Vector3(mark.x, mark.y, mark.z))
                setScaleVector(Vector3(mark.sx, mark.sy, mark.sz))
            }
        }
    }

    /**
     * 缺陷墙破损外观只跟已有校正预览证据走，不按 probe 着色。
     * [HouseLayout.DefectWallState.claimFixed] 为 true 时仍不画「已修好」，只当作不可用。
     */
    fun applyDefectWall(state: HouseLayout.DefectWallState) {
        val flagged = if (!state.available || state.claimFixed) emptySet() else state.bandIndices
        val chosen = picked
        for (i in wedges.indices) {
            val storey = HouseLayout.storeyForBand(i)
            val mat = bandMaterials[i]
            when {
                chosen != null && storey == chosen -> {
                    mat.setBaseColorTexture(SolidTextures.white())
                    mat.setBaseColor(SolidTextures.color4(pickedColors.getValue(storey)))
                }
                i in flagged -> {
                    // 裂纹贴图自带颜色，基色给白。
                    mat.setBaseColorTexture(SolidTextures.crackedTexture)
                    mat.setBaseColor(SolidTextures.color4(0xFFFFFFFF.toInt()))
                }
                else -> {
                    mat.setBaseColorTexture(SolidTextures.white())
                    mat.setBaseColor(SolidTextures.color4(solidColors.getValue(storey)))
                }
            }
        }
    }

    private fun refreshPickPlates() {
        val chosen = picked
        for ((storey, mat) in plateMaterials) {
            val argb = if (storey == chosen) plateLitColors.getValue(storey) else plateIdleColors.getValue(storey)
            mat.setBaseColor(SolidTextures.color4(argb))
        }
    }

    /**
     * 按房子布局放置 36 带，能量只轻微改变厚度。
     * 不按 probe 或选中状态改色。
     */
    private fun updateWedges(frame: AnalysisFrame, mode: ViewMode, grow: Float) {
        val spectrum = frame.spectrum
        val chosen = picked
        val active = if (chosen != null) chosen else storeyForPitch(frame.pitchHz)
        for (i in wedges.indices) {
            val energy = if (spectrum.isEmpty()) 0f else bandEnergy(spectrum, frame.spectrumHzPerBin, i)
            val pose = HouseLayout.poseForBand(i)
            val speaking = pose.storey == active
            val scale = HouseLayout.energyScale(pose, energy, if (speaking) grow else grow * 0.25f, true)
            var sx = scale.first
            var sy = scale.second
            var sz = scale.third
            if (chosen != null && pose.storey == chosen) {
                sx *= 1.45f
                sy *= 1.45f
                sz *= 1.45f
            } else if (speaking) {
                val extra = if (mode == ViewMode.PROFESSIONAL) 0.1f else 0.07f
                when (pose.thicknessAxis) {
                    HouseLayout.ThicknessAxis.X -> sx += extra
                    HouseLayout.ThicknessAxis.Y -> sy += extra
                    HouseLayout.ThicknessAxis.Z -> sz += extra
                }
            }
            wedges[i].components[TransformComponent::class.java]?.apply {
                setPosition(Vector3(pose.x, pose.y, pose.z))
                setScaleVector(Vector3(sx, sy, sz))
            }
        }
    }

    private fun storeyForPitch(hz: Double?): HouseLayout.Storey? {
        if (hz == null || hz < 40.0) return null
        return when {
            hz < HouseLayout.FOUNDATION_MID_HZ -> HouseLayout.Storey.FOUNDATION
            hz < HouseLayout.ROOF_MID_HZ -> HouseLayout.Storey.WALL
            else -> HouseLayout.Storey.ROOF
        }
    }

    private fun updatePitch(frame: AnalysisFrame, probe: InteractionProbe?, following: Boolean) {
        val targetMidi = frame.midi?.toDouble() ?: 69.0
        val currentMidi = if (frame.pitchHz != null) Tuning.midiFromHz(frame.pitchHz!!) else null
        val targetY = pitchY(targetMidi)
        val currentY = pitchY(currentMidi ?: targetMidi)
        // 音分误差同时做成左右偏移：右偏高、左偏低，垂直方向仍是音高位置。
        val xOffset = StageMapping.xFromCents(frame.cents ?: 0.0)
        val visible = frame.pitchHz != null
        targetMarker.components[TransformComponent::class.java]?.apply {
            setPosition(Vector3(0f, targetY, RULER_Z))
            setScaleVector(if (visible) Vector3(1f, 1f, 1f) else Vector3(0.4f, 0.4f, 0.4f))
        }
        val follow = following && probe?.kind == InteractionProbe.Kind.RULER && probe.followX != null && probe.followY != null
        val markerX = if (follow) probe!!.followX!! else xOffset
        val markerY = if (follow) probe!!.followY!! else currentY
        currentMarker.components[TransformComponent::class.java]?.apply {
            setPosition(Vector3(markerX, markerY, RULER_Z))
            setScaleVector(if (visible || follow) Vector3(1.15f, 1.15f, 1.15f) else Vector3(0.01f, 0.01f, 0.01f))
        }
        val midY = (targetY + currentY) / 2f
        val stemH = abs(currentY - targetY).coerceAtLeast(0.02f)
        errorStem.components[TransformComponent::class.java]?.apply {
            setPosition(Vector3(xOffset / 2f, midY, RULER_Z))
            setScaleVector(
                if (visible) Vector3(0.018f, stemH, 0.018f)
                else Vector3(0.001f, 0.001f, 0.001f),
            )
        }
    }

    private fun bandEnergy(spectrum: FloatArray, hzPerBin: Double, index: Int): Float =
        StageMapping.bandEnergy(spectrum, hzPerBin, index)

    private fun dynamicsScale(dbfs: Double): Float {
        val t = ((dbfs + 48.0) / 48.0).coerceIn(0.0, 1.0)
        return (0.45 + 0.7 * t).toFloat()
    }

    private fun updateProbeMarker(probe: InteractionProbe?, following: Boolean) {
        val show = probe?.kind == InteractionProbe.Kind.RULER
        val x = if (show) (probe?.followX ?: StageMapping.xFromCents(probe?.cents ?: 0.0)) else 0f
        val y = if (show) (probe?.followY ?: StageMapping.yFromMidi(probe?.midi ?: 69.0)) else pitchY(69.0)
        probeMarker.components[TransformComponent::class.java]?.apply {
            setPosition(Vector3(x, y, RULER_Z))
            setScaleVector(if (show && !following) Vector3(0.85f, 0.85f, 0.85f) else Vector3(0.01f, 0.01f, 0.01f))
        }
    }

    private fun updateFanProbe(probe: InteractionProbe?, approachBandIndex: Int?) {
        val index = when {
            probe?.kind == InteractionProbe.Kind.FAN && probe.bandIndex != null && probe.bandIndex in wedges.indices ->
                probe.bandIndex
            approachBandIndex != null && approachBandIndex in wedges.indices -> approachBandIndex
            else -> null
        }
        val show = index != null
        val pose = if (show) HouseLayout.poseForBand(index!!) else null
        fanProbe.components[TransformComponent::class.java]?.apply {
            if (pose != null) {
                setPosition(Vector3(pose.x, pose.y + 0.12f, pose.z))
            }
            setScaleVector(if (show) Vector3(0.12f, 0.12f, 0.12f) else Vector3(0.01f, 0.01f, 0.01f))
        }
    }

    fun fanEntity(index: Int): Entity? = wedges.getOrNull(index)

    fun overlayEntity(memberId: String): Entity? = overlay?.entityFor(memberId)

    private suspend fun finishInteraction() {
        val targets = wedges + ticks + pickPlates.values + listOf(ruler, rulerHit, targetMarker, currentMarker, errorStem, probeMarker)
        for (entity in targets) {
            entity.components[InteractableComponent::class.java] = InteractableComponent()
            entity.components[HoverEffectComponent::class.java] = HoverEffectComponent()
            runCatching { entity.createCollisionShapes(true) }
            yield()
        }
    }

    fun applyOverlay(scene: com.spatialcoach.soundarchitecture.audio.OverlayScene) {
        overlay?.apply(scene)
    }

    private fun pitchY(midi: Double): Float = StageMapping.yFromMidi(midi)

    companion object {
        const val BANDS = StageMapping.BANDS
        const val FAN_SPAN_DEG = StageMapping.FAN_SPAN_DEG
        const val RADIUS_SCALE = 1.05f
        const val FLOOR_Y = StageMapping.FLOOR_Y
        const val RULER_Z = StageMapping.RULER_Z
        const val RULER_HEIGHT = 1.9f
        const val PLATE_WIDTH = 0.50f
        const val PLATE_HEIGHT = 0.28f
        const val PLATE_DEPTH = 0.05f
        const val PLATE_GAP = 0.60f
        private const val CORRECTION_MARK_POOL = 4
    }
}
