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
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Text
import com.spatialcoach.soundarchitecture.audio.AnalysisBus
import com.spatialcoach.soundarchitecture.audio.AppPhase
import com.spatialcoach.soundarchitecture.audio.HouseLayout
import com.spatialcoach.soundarchitecture.audio.ImportSlot
import com.spatialcoach.soundarchitecture.stage.StageCue

/**
 * 控制台窗。舞台旁边常驻的那一扇。
 *
 * 开场时是用途面板与两条身份选择；选了身份之后，这里就是那条线的操作台，
 * 步骤、按钮、结论都在这里，不用去别处找。
 */
@Composable
fun CueWindowContent() {
    val import = rememberUserWavImporter()
    when (AnalysisBus.phase) {
        AppPhase.WELCOME -> StartPanel()
        AppPhase.PRACTICE -> ConsolePanel {
            PracticeFlowPanel(
                compact = true,
                referenceConfirmed = AnalysisBus.userImports.state.referenceConfirmed,
                onToggleReference = {
                    AnalysisBus.setPracticeReferenceConfirmed(!AnalysisBus.userImports.state.referenceConfirmed)
                },
                onImportFirst = { import(ImportSlot.FIRST) },
                onImportRetake = { import(ImportSlot.RETAKE) },
            )
        }
        AppPhase.PROFESSIONAL -> ConsolePanel {
            ProfessionalFlowPanel(compact = true)
        }
    }
}

/** 控制台骨架：上头是当前身份的操作台，下头是三块层牌与换身份入口。 */
@Composable
private fun ConsolePanel(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xF0141A24))
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        content()
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LayerPlate("地板 · 音量", HouseLayout.Storey.FOUNDATION, Color(0xFFFFB15A))
            LayerPlate("墙 · 音高", HouseLayout.Storey.WALL, Color(0xFF7EC8FF))
            LayerPlate("屋顶 · 音色", HouseLayout.Storey.ROOF, Color(0xFFFF8FB8))
            Text(
                "换个身份",
                color = WindowTheme.Ink,
                fontSize = 13.sp,
                modifier = Modifier
                    .clickable { AnalysisBus.backToWelcome() }
                    .padding(vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun LayerPlate(label: String, storey: HouseLayout.Storey, onColor: Color) {
    val on = StageCue.picked == storey
    Column(
        Modifier
            .width(190.dp)
            .height(64.dp)
            .background(if (on) onColor else Color(0xFF243044))
            .clickable { StageCue.toggle(storey) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(label, color = if (on) Color(0xFF141A24) else Color.White, fontSize = 22.sp)
    }
}
