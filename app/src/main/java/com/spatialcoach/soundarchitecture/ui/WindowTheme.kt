package com.spatialcoach.soundarchitecture.ui

import androidx.compose.ui.graphics.Color
import com.spatialcoach.soundarchitecture.audio.StatusTone

object WindowTheme {
    val Background = Color(0xFF0B0E14)
    val Panel = Color(0xFF151A24)
    val Amber = Color(0xFFD4B483)
    val AmberDim = Color(0xFFB8935C)
    val Ink = Color(0xFF8A97AD)
    val Line = Color(0xFF2A3344)
    val Good = Color(0xFF7DCEA0)
    val Warn = Color(0xFFD4B483)
    val Alert = Color(0xFFE07A5F)
    val CyanGlass = Color(0xFF7BA8B5)
    val Champagne = Color(0xFFD4B483)
    val Wireframe = Color(0xFFE8EEF4)

    fun colorOf(tone: StatusTone): Color = when (tone) {
        StatusTone.ALERT -> Alert
        StatusTone.WARN -> Warn
        StatusTone.NEUTRAL -> Ink
        StatusTone.OK -> Good
    }
}
