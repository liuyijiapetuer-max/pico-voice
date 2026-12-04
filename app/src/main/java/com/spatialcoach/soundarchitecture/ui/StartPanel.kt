package com.spatialcoach.soundarchitecture.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.spatialcoach.soundarchitecture.audio.AnalysisBus

/**
 * 开场面板：先说清这间房子能替用户做什么，再让用户选身份。
 *
 * 不在这里讲机制。机制（地板音量、墙音高、屋顶音色）留给选完线之后的层牌面板，
 * 免得用户第一眼看到的是一句说明书。
 */
@Composable
fun StartPanel() {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xF0141A24))
            .padding(horizontal = 26.dp, vertical = 18.dp),
    ) {
        Text("声之建筑 · 会听你演奏的房子", color = WindowTheme.Champagne, fontSize = 28.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "唱或弹进来：墙告诉你准不准，地板告诉你够不够响，屋顶告诉你亮不亮。",
            color = Color.White,
            fontSize = 17.sp,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LineCard(
                title = "我在练琴",
                detail = "跟一句练习弹或唱。房间当场告诉你差在哪，再录一遍，看两遍差在哪。",
                accent = WindowTheme.Amber,
                modifier = Modifier.weight(1f),
                onClick = { AnalysisBus.enterPractice() },
            )
            LineCard(
                title = "我在工作",
                detail = "导一段录音进去。走进频谱里找出有问题的那一段，修前后对照着听。",
                accent = WindowTheme.CyanGlass,
                modifier = Modifier.weight(1f),
                onClick = { AnalysisBus.enterProfessional() },
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "当前默认输入是内置合成示范。开麦或接 MIDI 会在你选线之后单独询问权限。",
            color = WindowTheme.Ink,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun LineCard(
    title: String,
    detail: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .background(Color(0xFF243044))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(title, color = accent, fontSize = 22.sp)
        Spacer(Modifier.height(4.dp))
        Text(detail, color = Color.White, fontSize = 14.sp)
    }
}
