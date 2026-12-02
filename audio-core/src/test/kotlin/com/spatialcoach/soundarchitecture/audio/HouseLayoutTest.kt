package com.spatialcoach.soundarchitecture.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class HouseLayoutTest {

    @Test
    fun mappingConstantsUnchanged() {
        assertEquals(36, StageMapping.BANDS)
        assertEquals(80.0, StageMapping.BAND_MIN_HZ, 0.0)
        assertEquals(8000.0, StageMapping.BAND_MAX_HZ, 0.0)
        assertEquals(120f, StageMapping.FAN_SPAN_DEG, 0.0f)
        assertEquals(0.85f, StageMapping.SPECTRUM_USABLE_FRACTION, 0.0f)
        assertEquals(-1.25f, StageMapping.RULER_Z, 0.0f)
    }

    @Test
    fun storeysFollowExistingBandHzRange() {
        val foundation = (0 until StageMapping.BANDS).filter {
            HouseLayout.storeyForBand(it) == HouseLayout.Storey.FOUNDATION
        }
        val walls = (0 until StageMapping.BANDS).filter {
            HouseLayout.storeyForBand(it) == HouseLayout.Storey.WALL
        }
        val roof = (0 until StageMapping.BANDS).filter {
            HouseLayout.storeyForBand(it) == HouseLayout.Storey.ROOF
        }
        assertEquals((0..12).toList(), foundation)
        assertEquals((13..24).toList(), walls)
        assertEquals((25..35).toList(), roof)
        foundation.forEach { assertTrue(HouseLayout.midHz(it) < 400.0) }
        walls.forEach {
            val mid = HouseLayout.midHz(it)
            assertTrue(mid >= 400.0 && mid < 2000.0)
        }
        roof.forEach { assertTrue(HouseLayout.midHz(it) >= 2000.0) }
    }

    @Test
    fun layoutIsWalkInHouseNotFlatPanel() {
        val poses = HouseLayout.allPoses()
        assertEquals(StageMapping.BANDS, poses.size)
        val foundation = poses.filter { it.storey == HouseLayout.Storey.FOUNDATION }
        val walls = poses.filter { it.storey == HouseLayout.Storey.WALL }
        val roof = poses.filter { it.storey == HouseLayout.Storey.ROOF }
        assertEquals(13, foundation.size)
        assertEquals(12, walls.size)
        assertEquals(11, roof.size)
        assertTrue(foundation.maxOf { it.y } < walls.minOf { it.y })
        assertTrue(walls.maxOf { it.y } < roof.minOf { it.y })
        // 四面都有墙或地基，不是只在一个平面上的扇面板
        assertTrue(poses.any { it.x < -0.8f })
        assertTrue(poses.any { it.x > 0.8f })
        assertTrue(poses.any { it.z < -1.0f })
        assertTrue(poses.any { it.z > 1.0f })
        val ys = poses.map { it.y }.distinct()
        assertTrue(ys.size >= 3)
        // 原点在房子内部：到外墙的距离大于门半宽，房屋把听者围在中间
        val wallMin = walls.minOf { sqrt(it.x * it.x + it.z * it.z) }
        assertTrue(wallMin > 0.7f)
        // 尺与叠合轨道的 z 落在前后墙之间
        assertTrue(StageMapping.RULER_Z > -HouseLayout.HALF_Z && StageMapping.RULER_Z < HouseLayout.HALF_Z)
        assertTrue(SpatialOverlay.OVERLAY_Z > -HouseLayout.HALF_Z && SpatialOverlay.OVERLAY_Z < HouseLayout.HALF_Z)
        // 前墙有门洞：门宽范围内没有与中墙同高的立板占满门口
        val blockingDoor = walls.filter {
            kotlin.math.abs(it.x) < HouseLayout.DOOR_WIDTH / 2f &&
                it.z < -1.0f &&
                it.y < 1.2f &&
                it.sy > 1.0f
        }
        assertTrue(blockingDoor.isEmpty())
    }

    @Test
    fun energyScaleDoesNotRebuildFanBars() {
        val wall = HouseLayout.poseForBand(18)
        val quiet = HouseLayout.energyScale(wall, energy = 0f, grow = 1f, showSpectrum = true)
        val loud = HouseLayout.energyScale(wall, energy = 1f, grow = 1f, showSpectrum = true)
        val pulse = kotlin.math.abs(loud.first - quiet.first) +
            kotlin.math.abs(loud.second - quiet.second) +
            kotlin.math.abs(loud.third - quiet.third)
        assertTrue(pulse <= HouseLayout.ENERGY_PULSE + 1e-4f)
        assertTrue(loud.second < 1.9f)
    }

    @Test
    fun nearestBandUsesApproachDistance() {
        val pose = HouseLayout.poseForBand(0)
        assertEquals(0, HouseLayout.nearestBandIndex(pose.x, pose.y, pose.z))
        assertNull(HouseLayout.nearestBandIndex(0f, 0.9f, 0f, maxDistance = 0.3f))
        val near = HouseLayout.nearestBandIndex(pose.x, pose.y, pose.z + 0.2f)
        assertEquals(0, near)
    }

    @Test
    fun defectWallEmptyInPracticeAndWithoutEvidence() {
        val practice = HouseLayout.defectWallState(ViewMode.PRACTICE, sessionWithBand(400.0, 800.0))
        assertFalse(practice.available)
        assertTrue(practice.bandIndices.isEmpty())
        assertFalse(practice.claimFixed)
        assertEquals(false, practice.claimFixed)
        assertTrue(practice.status.contains("练习模式"))
        assertFalse(practice.status.contains("已修好"))

        val professionalEmpty = HouseLayout.defectWallState(ViewMode.PROFESSIONAL, null)
        assertFalse(professionalEmpty.available)
        assertTrue(professionalEmpty.bandIndices.isEmpty())
        assertFalse(professionalEmpty.claimFixed)
        assertEquals(HouseLayout.DEFECT_EMPTY_STATUS, professionalEmpty.status)

        val insufficient = HouseLayout.defectWallState(
            ViewMode.PROFESSIONAL,
            sessionWithBand(400.0, 800.0, sufficient = false),
        )
        assertFalse(insufficient.available)
        assertFalse(insufficient.claimFixed)
    }

    @Test
    fun defectWallUsesExistingBandEnergyEvidenceAndKeepsClaimFixedFalse() {
        val session = sessionWithBand(lowHz = 422.0, highHz = 800.0)
        val state = HouseLayout.defectWallState(ViewMode.PROFESSIONAL, session)
        assertTrue(state.available)
        assertFalse(state.claimFixed)
        assertEquals(false, state.claimFixed)
        assertTrue(state.bandIndices.isNotEmpty())
        state.bandIndices.forEach { index ->
            val (lo, hi) = StageMapping.bandHzRange(index)
            assertTrue(hi > 422.0 && lo < 800.0)
        }
        assertTrue(state.status.contains("claimFixed 仍为 false"))
        assertFalse(state.status.contains("已修好") && !state.status.contains("不是已修好"))
    }

    @Test
    fun defectWallLeavesClickEvidenceUnmapped() {
        val clip = silentClip()
        val evidence = CorrectionEvidence(
            kind = CorrectionEvidenceKind.CLICK_RESIDUAL,
            metricLabel = "click",
            dropDb = 2.0,
            dryRms = 0.2,
            wetRms = 0.1,
            isSufficient = true,
        )
        val session = CorrectionSession(
            fileId = "lab",
            sourceName = "lab",
            dry = clip,
            preview = preview(clip, evidence),
        )
        val state = HouseLayout.defectWallState(ViewMode.PROFESSIONAL, session)
        assertFalse(state.available)
        assertTrue(state.bandIndices.isEmpty())
        assertFalse(state.claimFixed)
        assertEquals(HouseLayout.DEFECT_CLICK_UNMAPPED_STATUS, state.status)
    }

    @Test
    fun practiceDoesNotLeakProfessionalDefectBands() {
        val session = sessionWithBand(80.0, 200.0)
        val practice = HouseLayout.defectWallState(ViewMode.PRACTICE, session)
        assertTrue(practice.bandIndices.isEmpty())
        assertFalse(CorrectionModeGate.correctionVisible(ViewMode.PRACTICE))
        assertFalse(CorrectionModeGate.leaksCorrectionIntoPractice(ViewMode.PRACTICE, session))
    }

    private fun sessionWithBand(lowHz: Double, highHz: Double, sufficient: Boolean = true): CorrectionSession {
        val clip = silentClip()
        val evidence = CorrectionEvidence(
            kind = CorrectionEvidenceKind.BAND_ENERGY,
            metricLabel = "band",
            dropDb = 3.0,
            dryRms = 0.2,
            wetRms = 0.1,
            isSufficient = sufficient,
            band = FrequencyBand(lowHz, highHz),
        )
        return CorrectionSession(
            fileId = "lab",
            sourceName = "lab",
            dry = clip,
            preview = preview(clip, evidence),
        )
    }

    private fun preview(clip: PcmClip, evidence: CorrectionEvidence): CorrectionPreviewResult =
        CorrectionPreviewResult(
            status = CorrectionStatus.PREVIEW,
            rejectReason = null,
            dry = clip,
            wet = clip,
            evidence = evidence,
            claimFixed = false,
            operatorDescription = "lab",
            rangeStartMs = 0L,
            rangeEndMs = 100L,
        )

    private fun silentClip(): PcmClip =
        PcmClip(samples = floatArrayOf(0f, 0f, 0f, 0f), sampleRate = 44_100, label = "lab", sourceName = "lab")
}
