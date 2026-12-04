package com.spatialcoach.soundarchitecture.stage

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.spatialcoach.soundarchitecture.audio.HouseLayout

/** 层牌名字和那一句提示。给空间窗口读，不画进贴图。 */
object StageCue {
    var picked by mutableStateOf<HouseLayout.Storey?>(null)

    val line: String
        get() = when (picked) {
            HouseLayout.Storey.FOUNDATION -> "你点的是地板，这一层是音量，橙色鼓出来了。"
            HouseLayout.Storey.WALL -> "你点的是墙，这一层是音高，蓝色鼓出来了。"
            HouseLayout.Storey.ROOF -> "你点的是屋顶，这一层是音色，粉色鼓出来了。"
            null -> "点一块。地板是音量，墙是音高，屋顶是音色。"
        }

    fun toggle(storey: HouseLayout.Storey) {
        picked = if (picked == storey) null else storey
    }
}
