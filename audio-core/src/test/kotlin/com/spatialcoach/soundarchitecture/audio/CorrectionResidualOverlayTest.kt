package com.spatialcoach.soundarchitecture.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CorrectionResidualOverlayTest {

    @Test
    fun practiceModeYieldsInvisibleEmptyOverlay() {
        val dry = LabCorrectionFixtures.humUnderTone()
        var session = CorrectionWorkflow.start(LabCorrectionFixtures.HUM_FILE_ID, dry)
        session = CorrectionWorkflow.preview(
            session,
            CorrectionRequest(
                startMs = 0L,
                endMs = dry.durationMs,
                operator = CorrectionOperatorKind.BAND_ATTENUATE,
                band = LabCorrectionFixtures.INTERFERER_BAND,
                attenuationDb = 12.0,
            ),
        )
        assertNotNull(session.preview)
        val scene = CorrectionResidualOverlay.layout(ViewMode.PRACTICE, session)
        assertFalse(scene.visible)
        assertTrue(scene.marks.isEmpty())
        assertFalse(scene.claimFixed)
        assertTrue(CorrectionText.PRACTICE_HIDES_CORRECTION in scene.note, scene.note)
        assertNull(scene.dryClip)
        assertNull(scene.wetClip)
    }

    @Test
    fun professionalWithoutPreviewDoesNotDraw() {
        val dry = LabCorrectionFixtures.humUnderTone()
        val session = CorrectionWorkflow.start(LabCorrectionFixtures.HUM_FILE_ID, dry)
        assertNull(session.preview)
        val scene = CorrectionResidualOverlay.layout(ViewMode.PROFESSIONAL, session)
        assertFalse(scene.visible)
        assertTrue(scene.marks.isEmpty())
        assertFalse(scene.claimFixed)
        assertTrue("尚未生成预览" in scene.note, scene.note)
    }

    @Test
    fun professionalBandPreviewMarksComeFromSamePreviewDryWetNotNewOperator() {
        val dry = LabCorrectionFixtures.humUnderTone()
        var session = CorrectionWorkflow.start(LabCorrectionFixtures.HUM_FILE_ID, dry)
        session = CorrectionWorkflow.preview(
            session,
            CorrectionRequest(
                startMs = 0L,
                endMs = dry.durationMs,
                operator = CorrectionOperatorKind.BAND_ATTENUATE,
                band = LabCorrectionFixtures.INTERFERER_BAND,
                attenuationDb = 12.0,
            ),
        )
        val preview = assertNotNull(session.preview)
        assertEquals(CorrectionStatus.PREVIEW, preview.status)
        assertFalse(preview.claimFixed)
        val scene = CorrectionResidualOverlay.layout(ViewMode.PROFESSIONAL, session)
        assertTrue(scene.visible)
        assertFalse(scene.claimFixed)
        assertEquals(CorrectionEvidenceKind.BAND_ENERGY, scene.evidenceKind)
        assertEquals(preview.dry, scene.dryClip)
        assertEquals(preview.wet, scene.wetClip)
        assertEquals(preview.dry.sourceName, scene.drySourceName)
        assertEquals(preview.wet!!.sourceName, scene.wetSourceName)
        assertEquals(2, scene.marks.size)
        assertEquals(CorrectionResidualRole.BEFORE, scene.marks[0].role)
        assertEquals(CorrectionResidualRole.AFTER, scene.marks[1].role)
        assertTrue(scene.marks[0].sy >= scene.marks[1].sy || preview.evidence!!.wetBandRms <= preview.evidence!!.dryBandRms)
        assertTrue("不是已修好" in scene.marks[1].label || CorrectionText.NEVER_CLAIM_FIXED in scene.note, scene.note)
        assertFalse(CorrectionModeGate.leaksPracticeImprovementIntoCorrection(scene.note))
    }

    @Test
    fun professionalClickPreviewUsesExistingDeClickEvidenceAndKeepsClaimFixedFalse() {
        val dry = LabCorrectionFixtures.clicksOnTone()
        var session = CorrectionWorkflow.start(LabCorrectionFixtures.CLICK_FILE_ID, dry)
        session = CorrectionWorkflow.preview(
            session,
            CorrectionRequest(
                startMs = 0L,
                endMs = dry.durationMs,
                operator = CorrectionOperatorKind.DE_CLICK,
            ),
        )
        val preview = assertNotNull(session.preview)
        assertFalse(preview.claimFixed)
        val scene = CorrectionResidualOverlay.layout(ViewMode.PROFESSIONAL, session)
        assertTrue(scene.visible, scene.note)
        assertFalse(scene.claimFixed)
        assertEquals(CorrectionEvidenceKind.CLICK_RESIDUAL, scene.evidenceKind)
        assertEquals(preview.dry, scene.dryClip)
        assertEquals(preview.wet, scene.wetClip)
        assertEquals(2, scene.marks.size)
        if (preview.evidence!!.hitRatioFloor) {
            assertTrue("1e-4" in scene.note || "比值地板" in scene.note, scene.note)
            assertFalse("约下降 80 dB" in scene.note, scene.note)
            assertTrue(CorrectionText.NEVER_CLAIM_FIXED in scene.note, scene.note)
        }
    }

    @Test
    fun overlappingBandIndicesUseStageMappingNotASecondScale() {
        val indices = CorrectionResidualOverlay.overlappingBandIndices(LabCorrectionFixtures.INTERFERER_BAND)
        assertTrue(indices.isNotEmpty())
        val band = LabCorrectionFixtures.INTERFERER_BAND
        if (band.highHz <= StageMapping.BAND_MIN_HZ) {
            assertEquals(listOf(0), indices)
            val (lo, hi) = StageMapping.bandHzRange(0)
            assertEquals(StageMapping.BAND_MIN_HZ, lo)
            assertTrue(hi > lo)
        } else {
            for (i in indices) {
                val (lo, hi) = StageMapping.bandHzRange(i)
                assertTrue(hi > band.lowHz)
                assertTrue(lo < band.highHz)
            }
        }
        val (x, z) = CorrectionResidualOverlay.fanXZ(indices.first())
        val pose = HouseLayout.poseForBand(indices.first())
        assertEquals(pose.x, x)
        assertEquals(pose.z, z)
        assertTrue(x in -HouseLayout.HALF_X - 0.02f..HouseLayout.HALF_X + 0.02f)
        assertTrue(z in -HouseLayout.HALF_Z - 0.02f..HouseLayout.HALF_Z + 0.02f)
    }
}
