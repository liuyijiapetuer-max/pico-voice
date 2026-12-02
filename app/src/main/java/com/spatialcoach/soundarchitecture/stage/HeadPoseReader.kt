package com.spatialcoach.soundarchitecture.stage

import com.pico.spatial.tracking.hmd.HMDTrackingProvider

/**
 * 读取官方 [HMDTrackingProvider] 的头显位置，供走近突出一带使用。
 * 位姿坐标系是否与舞台 SoundField 本地坐标一致，尚未头显验收；取不到位姿时走近突出不可用。
 * 这不是自研追踪，也不把「可绕建筑行走耳听」写成已达成。
 */
object HeadPoseReader {
    private val provider = HMDTrackingProvider()
    private var startAttempted = false
    private var startFailed = false

    data class Reading(
        val x: Float? = null,
        val y: Float? = null,
        val z: Float? = null,
        val status: String,
    )

    fun read(): Reading {
        if (!startAttempted) {
            startAttempted = true
            try {
                provider.start()
            } catch (error: Throwable) {
                startFailed = true
                return Reading(
                    status = "官方 HMDTrackingProvider 启动失败，走近突出不可用，点选仍可突出一带。空间音频未头显验收。",
                )
            }
        }
        if (startFailed) {
            return Reading(
                status = "官方 HMDTrackingProvider 启动失败，走近突出不可用，点选仍可突出一带。空间音频未头显验收。",
            )
        }
        val position = try {
            HmdPoseAccess.positionOrNull(provider)
        } catch (error: Throwable) {
            null
        }
        if (position == null) {
            return Reading(
                status = "官方 HMDTrackingProvider 暂无位姿，走近突出不可用，点选仍可突出一带。空间音频未头显验收。",
            )
        }
        return Reading(
            x = position.x,
            y = position.y,
            z = position.z,
            status = "已读取官方头显位姿并用于走近突出最近一带（与舞台坐标是否同系未头显验收）。" +
                "一路对象音无法让附近多面同时出声。空间音频未头显验收。",
        )
    }
}
