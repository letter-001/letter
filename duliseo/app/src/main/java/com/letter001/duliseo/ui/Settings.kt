package com.letter001.duliseo.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.letter001.duliseo.AppData
import com.letter001.duliseo.Backup
import com.letter001.duliseo.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun SettingsScreen(store: Store, data: AppData, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val fileName = "둘이서-백업-${LocalDate.now()}.zip"
    BackHandler(busy) {}

    fun work(failed: String, block: suspend () -> String) {
        busy = true
        scope.launch {
            status = try {
                withContext(Dispatchers.IO) { block() }
            } catch (_: IOException) {
                failed
            } catch (_: SecurityException) {
                failed
            } catch (_: IllegalArgumentException) {
                failed
            }
            busy = false
        }
    }
    val progress = { i: Int, n: Int -> status = "사진 $i / $n" }

    val saver = rememberLauncherForActivityResult(CreateDocument("application/zip")) { uri ->
        if (uri != null) work("백업하지 못했어요. 저장 공간을 확인하고 다시 해 주세요.") {
            Backup.write(store, context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException(), progress)
            store.update { it.copy(lastBackupAt = System.currentTimeMillis()) }
            "백업을 저장했어요."
        }
    }
    val opener = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) work("둘이서 백업 파일이 아니거나 파일이 손상됐어요. 지금 기록은 그대로예요.") {
            val r = Backup.read(context, store, context.contentResolver.openInputStream(uri) ?: throw IOException())
            "기록 ${r.entries}개와 사진 ${r.photos}장을 가져왔어요."
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar("백업", { if (!busy) onBack() })
        Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
            val photos = data.liveEntries.sumOf { it.photos.size }
            Text("기록 ${data.liveEntries.size}개, 사진 ${photos}장", style = T.headlineMedium)
            val last = if (data.lastBackupAt == 0L) "아직 백업한 적이 없어요"
            else "마지막 백업 " + longDate(Instant.ofEpochMilli(data.lastBackupAt).atZone(ZoneId.systemDefault()).toLocalDate())
            Text(last, style = T.bodyMedium, color = Sub)
            Spacer(Modifier.height(24.dp))
            Button({ saver.launch(fileName) }, Modifier.fillMaxWidth().height(52.dp), enabled = !busy) { Text("백업 파일 저장") }
            Note("기록과 원본 사진을 파일 하나로 저장해요. 저장할 곳으로 구글 드라이브도 고를 수 있어요.")
            OutlinedButton({
                work("보낼 파일을 만들지 못했어요. 저장 공간을 확인해 주세요.") {
                    val dir = File(context.cacheDir, "share").apply { deleteRecursively(); mkdirs() }
                    val file = File(dir, fileName)
                    Backup.write(store, file.outputStream(), progress)
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                    withContext(Dispatchers.Main) {
                        context.startActivity(Intent.createChooser(
                            Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, uri)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null))
                    }
                    "보낼 파일을 만들었어요."
                }
            }, Modifier.fillMaxWidth().height(52.dp), enabled = !busy, colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink)) { Text("상대방에게 보내기") }
            Note("받은 사람은 아래 '백업 파일 가져오기'로 열면 돼요.")
            OutlinedButton({ opener.launch(arrayOf("application/zip", "application/octet-stream")) },
                Modifier.fillMaxWidth().height(52.dp), enabled = !busy, colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink)) { Text("백업 파일 가져오기") }
            Note("지금 기록을 지우지 않고 합쳐요. 같은 항목은 나중에 고친 쪽이 남아요.")
            status?.let { Text(it, Modifier.padding(top = 8.dp), style = T.titleSmall) }
        }
    }
}

@Composable
private fun Note(text: String) =
    Text(text, Modifier.padding(top = 8.dp, bottom = 24.dp), style = T.bodySmall, color = Sub)
