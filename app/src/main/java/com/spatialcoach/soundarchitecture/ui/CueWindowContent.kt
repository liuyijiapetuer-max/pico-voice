package com.spatialcoach.soundarchitecture.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.spatialcoach.soundarchitecture.audio.HouseLayout
import com.spatialcoach.soundarchitecture.stage.StageCue

/** 一句话提示和三个层名。文字由空间窗口排版，不烘进贴图。 */
@Composable
fun CueWindowContent() {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xF0141A24))
            .padding(horizontal = 28.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(StageCue.line, color = Color.White, fontSize = 44.sp)
        Row(
            Modifier.padding(top = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CueName("地板 · 音量", HouseLayout.Storey.FOUNDATION, Color(0xFFFFB15A))
            CueName("墙 · 音高", HouseLayout.Storey.WALL, Color(0xFF7EC8FF))
            CueName("屋顶 · 音色", HouseLayout.Storey.ROOF, Color(0xFFFF8FB8))
        }
    }
}

@Composable
private fun CueName(label: String, storey: HouseLayout.Storey, onColor: Color) {
    val on = StageCue.picked == storey
    Column(
        Modifier
            .width(240.dp)
            .height(120.dp)
            .background(if (on) onColor else Color(0xFF243044))
            .clickable { StageCue.toggle(storey) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(label, color = if (on) Color(0xFF141A24) else Color.White, fontSize = 36.sp)
    }
}
