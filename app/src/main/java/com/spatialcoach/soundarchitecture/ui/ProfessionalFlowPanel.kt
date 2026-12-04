package com.spatialcoach.soundarchitecture.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.spatialcoach.soundarchitecture.audio.AnalysisBus

/**
 * 专业线的工作流顺序。引擎已有，这里把「先做什么后做什么」摆到最前面。
 */
@Composable
fun ProfessionalFlowPanel(compact: Boolean = false) {
    val titleSize = if (compact) 17.sp else 20.sp
    val bodySize = if (compact) 13.sp else 14.sp
    val gap = if (compact) 4.dp else 8.dp

    Text("专业的人这样用", color = WindowTheme.Champagne, fontSize = titleSize)
    Spacer(Modifier.height(gap))
    Text("1 导一段录音进来（人声、乐器、整轨都行）", color = Color.White, fontSize = bodySize)
    Spacer(Modifier.height(3.dp))
    Text("2 走进频谱：36 根柱子就是 36 个频带，哪一段塌了一眼看到", color = Color.White, fontSize = bodySize)
    Spacer(Modifier.height(3.dp))
    Text("3 选中问题段，和参考轨叠在一起听", color = Color.White, fontSize = bodySize)
    Spacer(Modifier.height(3.dp))
    Text("4 要改就改，改前后对照着听", color = Color.White, fontSize = bodySize)
    Spacer(Modifier.height(gap))
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            "打开频谱窗与动态窗",
            color = WindowTheme.Amber,
            fontSize = bodySize,
            modifier = Modifier
                .clickable { AnalysisBus.requestOpenAnalysisWindows() }
                .padding(vertical = 3.dp),
        )
    }
}
