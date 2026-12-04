package com.spatialcoach.soundarchitecture.platform

import android.util.Log
import com.spatialcoach.soundarchitecture.BuildConfig

/** 启动序列。logcat 过滤 SoundArchitecture。 */
object RunLog {
    const val TAG = "SoundArchitecture"

    fun line(event: String, detail: String = "") {
        val extra = if (detail.isEmpty()) "" else " $detail"
        Log.i(TAG, "event=$event version=${BuildConfig.VERSION_NAME} built=${BuildConfig.BUILD_TIME}$extra")
    }
}
