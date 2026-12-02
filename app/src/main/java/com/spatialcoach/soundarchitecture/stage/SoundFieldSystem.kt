package com.spatialcoach.soundarchitecture.stage

import com.pico.spatial.core.ecs.SceneUpdateContext
import com.pico.spatial.core.ecs.System
import com.spatialcoach.soundarchitecture.audio.AnalysisBus
import com.spatialcoach.soundarchitecture.audio.HouseLayout

/** 框架要求 System 有公开无参构造，所以运行时从 [SoundFieldRuntime] 取当前实例。 */
class SoundFieldSystem : System() {
    override fun update(context: SceneUpdateContext) {
        val runtime = SoundFieldRuntime.current ?: return
        val field = runtime.field
        val approachReading = HeadPoseReader.read()
        val approachIndex = if (approachReading.x != null && approachReading.y != null && approachReading.z != null) {
            HouseLayout.nearestBandIndex(approachReading.x, approachReading.y, approachReading.z)
        } else {
            null
        }
        field.apply(
            AnalysisBus.frame,
            AnalysisBus.mode,
            AnalysisBus.probe,
            AnalysisBus.followingHand,
            approachIndex,
        )
        field.applyOverlay(AnalysisBus.overlayScene)
        field.applyCorrection(AnalysisBus.mode, AnalysisBus.correctionSession)
        val defect = HouseLayout.defectWallState(AnalysisBus.mode, AnalysisBus.correctionSession)
        field.applyDefectWall(defect)
        AnalysisBus.publishHouseRuntime(defect.status, approachIndex, approachReading.status)
    }
}

class SoundFieldRuntime(val field: SoundField) {
    companion object {
        @Volatile
        var current: SoundFieldRuntime? = null
            private set

        fun install(runtime: SoundFieldRuntime) {
            current = runtime
        }

        fun uninstall() {
            current = null
        }
    }
}
