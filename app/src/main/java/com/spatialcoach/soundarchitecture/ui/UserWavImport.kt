package com.spatialcoach.soundarchitecture.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.spatialcoach.soundarchitecture.audio.AnalysisBus
import com.spatialcoach.soundarchitecture.audio.ImportSlot
import com.spatialcoach.soundarchitecture.audio.UserWavImporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 用户导入录音的入口。控制台窗与教练窗共用同一个实现，
 * 免得两个窗各写一套令牌规则。
 *
 * 返回的函数按槽位发起导入：第一遍或重奏。
 */
@Composable
fun rememberUserWavImporter(): (ImportSlot) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingSlot by remember { mutableStateOf<ImportSlot?>(null) }

    val openWav = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val slot = pendingSlot
        pendingSlot = null
        if (uri == null) {
            AnalysisBus.onImportCancelled()
            return@rememberLauncherForActivityResult
        }
        if (!AnalysisBus.userImports.state.referenceConfirmed || slot == null) {
            AnalysisBus.failImport("未确认固定练习谱，或导入槽位无效。")
            return@rememberLauncherForActivityResult
        }
        val token = AnalysisBus.beginUserImport(slot.id)
        if (token == null) {
            AnalysisBus.failImport("导入槽位无效。")
            return@rememberLauncherForActivityResult
        }
        val job = scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    UserWavImporter.load(
                        context,
                        uri,
                        takeId = slot.id,
                        referenceConfirmed = AnalysisBus.userImports.state.referenceConfirmed,
                        cancelled = { !isActive || !AnalysisBus.isImportCurrent(token) },
                    )
                }
                ensureActive()
                if (!AnalysisBus.isImportCurrent(token)) return@launch
                AnalysisBus.publishUserImport(token, result)
            } catch (e: CancellationException) {
                AnalysisBus.onImportJobCancelled(token)
                throw e
            }
        }
        AnalysisBus.replaceImportJob(slot.id, job)
    }

    return { slot ->
        if (!AnalysisBus.userImports.state.referenceConfirmed) {
            AnalysisBus.failImport("请先确认固定练习谱。")
        } else {
            pendingSlot = slot
            openWav.launch(arrayOf("audio/wav", "audio/x-wav", "audio/wave", "audio/*"))
        }
    }
}
