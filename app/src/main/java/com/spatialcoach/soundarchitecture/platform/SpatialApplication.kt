package com.spatialcoach.soundarchitecture.platform

import android.app.Application
import android.os.Process
import com.pico.spatial.ui.foundation.dsl.launch
import com.spatialcoach.soundarchitecture.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            RunLog.line("异常", "${thread.name} ${error.javaClass.simpleName} ${error.message}")
            previous?.uncaughtException(thread, error)
        }
        RunLog.line("进程启动", "pid=${Process.myPid()}")
        launch(::mainApp)
    }
}