package com.letter001.duliseo.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.letter001.duliseo.AppData
import com.letter001.duliseo.AppJson
import com.letter001.duliseo.Backup
import com.letter001.duliseo.Dday
import com.letter001.duliseo.DdayType
import com.letter001.duliseo.Entry
import com.letter001.duliseo.Kind
import com.letter001.duliseo.Store
import com.letter001.duliseo.headline
import com.letter001.duliseo.parseDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate

private val EntrySaver = Saver<Entry, String>({ AppJson.encodeToString(it) }, { AppJson.decodeFromString<Entry>(it) })
private val DdaySaver = Saver<Dday, String>({ AppJson.encodeToString(it) }, { AppJson.decodeFromString<Dday>(it) })

@Composable
private fun PlainField(value: String, hint: String, style: TextStyle, modifier: Modifier = Modifier, single: Boolean = false, onChange: (String) -> Unit) {
    BasicTextField(
        value, onChange, modifier.fillMaxWidth().semantics { contentDescription = hint },
        textStyle = style.copy(color = Ink), cursorBrush = SolidColor(Ink), singleLine = single,
        decorationBox = { inner -> Box { if (value.isEmpty()) Text(hint, style = style, color = Color(0xFF9A9A9A)); inner() } },
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 56.dp).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = T.bodyLarge, color = Sub)
        Switch(checked, null, colors = SwitchDefaults.colors(
            checkedTrackColor = Yellow, checkedThumbColor = Ink,
            uncheckedTrackColor = Color.White, uncheckedThumbColor = Color(0xFFBDBDBD), uncheckedBorderColor = Color(0xFFBDBDBD),
        ))
    }
}

@Composable
fun EntryEditor(
    store: Store, original: Entry, categories: List<String>, today: LocalDate,
    onClose: () -> Unit, onViewPhotos: (List<String>, Int) -> Unit,
) {
    var draft by rememberSaveable(stateSaver = EntrySaver) { mutableStateOf(original) }
    var picking by remember { mutableStateOf<String?>(null) }
    var asking by remember { mutableStateOf<String?>(null) }
    var copying by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNew = original.createdAt == 0L
    val bucket = original.kind == Kind.BUCKET

    val picker = rememberLauncherForActivityResult(PickMultipleVisualMedia(50)) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            copying = true
            val names = withContext(Dispatchers.IO) { uris.map(store::addPhoto) }
            draft = draft.copy(photos = draft.photos + names.filterNotNull())
            copying = false
            val failed = names.count { it == null }
            if (failed > 0) Toast.makeText(context, "사진 ${failed}장을 불러오지 못했어요", Toast.LENGTH_LONG).show()
        }
    }
    val discard = {
        store.deletePhotos(draft.photos - original.photos.toSet())
        onClose()
    }
    val leave = { if (copying) Unit else if (draft == original) onClose() else asking = "leave" }
    val canSave = !copying && (draft.title.isNotBlank() || (!bucket && (draft.memo.isNotBlank() || draft.photos.isNotEmpty())))
    BackHandler { leave() }

    Column(Modifier.fillMaxSize()) {
        TopBar(if (bucket) "버킷" else "기록", { leave() }) {
            TextButton({ store.save(draft.copy(title = draft.title.trim())); onClose() }, enabled = canSave) { Text("저장") }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            PlainField(
                draft.title, if (bucket) "같이 하고 싶은 일" else "제목", T.headlineMedium,
                Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            ) { draft = draft.copy(title = it) }

            if (bucket) {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (categories + draft.category).filter { it.isNotBlank() }.distinct().forEach { c ->
                        Chip(c, draft.category == c) { draft = draft.copy(category = if (draft.category == c) "" else c) }
                    }
                    Chip("+ 새 분류", false) { asking = "category" }
                }
                Spacer(Modifier.height(12.dp))
                Hairline()
                FieldRow("하기로 한 날", parseDate(draft.planned)?.let(::longDate) ?: "정하기", draft.planned != null) { picking = "planned" }
                Hairline()
                SwitchRow("완료", draft.done) {
                    draft = draft.copy(done = it, date = if (it) draft.date ?: today.toString() else null)
                }
                if (draft.done) {
                    Hairline()
                    FieldRow("완료한 날", parseDate(draft.date)?.let(::longDate) ?: "정하기", draft.date != null) { picking = "date" }
                }
            } else {
                Hairline()
                FieldRow("날짜", parseDate(draft.date)?.let(::longDate) ?: "정하기", draft.date != null) { picking = "date" }
            }
            Hairline()

            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    Modifier.size(104.dp).clip(RoundedCornerShape(10.dp)).background(Field)
                        .clickable(enabled = !copying, role = Role.Button) {
                            picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                        },
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (copying) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Filled.Add, null, tint = Ink)
                        Text("사진 추가", style = T.labelMedium)
                    }
                }
                draft.photos.forEachIndexed { i, name ->
                    Box(Modifier.size(104.dp)) {
                        Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClickLabel = "크게 보기") { onViewPhotos(draft.photos, i) }) {
                            PhotoThumb(name, 104)
                        }
                        Box(
                            Modifier.align(Alignment.TopEnd).size(40.dp).clickable(role = Role.Button) {
                                if (name !in original.photos) store.deletePhotos(listOf(name))
                                draft = draft.copy(photos = draft.photos - name)
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.Close, "사진 빼기",
                                Modifier.size(24.dp).clip(CircleShape).background(Color.White).padding(4.dp), tint = Ink,
                            )
                        }
                    }
                }
            }

            PlainField(
                draft.memo, "메모", T.bodyLarge,
                Modifier.padding(horizontal = 24.dp).heightIn(min = 140.dp),
            ) { draft = draft.copy(memo = it) }

            if (!isNew) TextButton({ asking = "delete" }, Modifier.padding(horizontal = 12.dp)) { Text("삭제", color = Danger) }
        }
    }

    picking?.let { field ->
        val current = parseDate(if (field == "planned") draft.planned else draft.date) ?: today
        PickDate(
            current,
            onClear = if (field == "planned" && draft.planned != null) ({ draft = draft.copy(planned = null) }) else null,
            onDismiss = { picking = null },
        ) { draft = if (field == "planned") draft.copy(planned = it.toString()) else draft.copy(date = it.toString()) }
    }
    when (asking) {
        "leave" -> Confirm("저장하지 않고 나갈까요?", "방금 고친 내용이 사라져요.", "나가기", { asking = null }) { discard() }
        "delete" -> Confirm("삭제할까요?", "메모와 사진 ${original.photos.size}장도 함께 지워져요.", "삭제", { asking = null }) {
            store.deletePhotos(draft.photos - original.photos.toSet())
            store.delete(original)
            onClose()
        }
        "category" -> CategoryDialog({ asking = null }) { draft = draft.copy(category = it) }
    }
}

@Composable
private fun CategoryDialog(onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color.White,
        title = { Text("새 분류") },
        text = { OutlinedTextField(name, { name = it.take(12) }, singleLine = true, label = { Text("이름") }) },
        confirmButton = { TextButton({ onDone(name.trim()); onDismiss() }, enabled = name.isNotBlank()) { Text("추가") } },
        dismissButton = { TextButton(onDismiss) { Text("취소") } },
    )
}

@Composable
fun DdayEditor(store: Store, original: Dday, today: LocalDate, onClose: () -> Unit) {
    var draft by rememberSaveable(stateSaver = DdaySaver) { mutableStateOf(original) }
    var picking by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf<String?>(null) }
    val leave = { if (draft == original) onClose() else asking = "leave" }
    BackHandler { leave() }

    Column(Modifier.fillMaxSize()) {
        TopBar("디데이", { leave() }) {
            TextButton(
                { store.save(draft.copy(title = draft.title.trim())); onClose() },
                enabled = draft.title.isNotBlank() && parseDate(draft.date) != null,
            ) { Text("저장") }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            PlainField(draft.title, "이름 (예: 생일)", T.headlineMedium, Modifier.padding(horizontal = 24.dp, vertical = 16.dp), single = true) {
                draft = draft.copy(title = it)
            }
            Text(draft.headline(today), Modifier.padding(horizontal = 24.dp), style = T.displayLarge)
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(DdayType.SINCE to "함께한 날", DdayType.YEARLY to "매년 반복", DdayType.ONCE to "한 번만").forEach { (t, label) ->
                    Chip(label, draft.type == t) { draft = draft.copy(type = t) }
                }
            }
            Text(
                when (draft.type) {
                    DdayType.SINCE -> "그날을 1일로 세고 100일 단위와 매년 기념일을 알려줘요."
                    DdayType.YEARLY -> "생일처럼 매년 돌아오는 날이에요."
                    DdayType.ONCE -> "여행이나 약속처럼 하루만 세요."
                },
                Modifier.padding(horizontal = 24.dp, vertical = 12.dp), style = T.bodySmall, color = Sub,
            )
            Hairline()
            FieldRow("날짜", parseDate(draft.date)?.let(::longDate) ?: "정하기") { picking = true }
            Hairline()
            SwitchRow("홈과 위젯에 크게 보기", draft.main) { draft = draft.copy(main = it) }
            Hairline()
            if (original.updatedAt != 0L) {
                Spacer(Modifier.height(16.dp))
                TextButton({ asking = "delete" }, Modifier.padding(horizontal = 12.dp)) { Text("삭제", color = Danger) }
            }
        }
    }
    if (picking) PickDate(parseDate(draft.date) ?: today, onDismiss = { picking = false }) { draft = draft.copy(date = it.toString()) }
    when (asking) {
        "leave" -> Confirm("저장하지 않고 나갈까요?", "방금 고친 내용이 사라져요.", "나가기", { asking = null }, onClose)
        "delete" -> Confirm("삭제할까요?", "'${original.title}' 디데이를 지워요.", "삭제", { asking = null }) { store.delete(original); onClose() }
    }
}

@Composable
fun DdayList(data: AppData, today: LocalDate, open: (Screen) -> Unit, onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            TopBar("디데이", onBack) {
                TextButton({ open(Screen.EditDday(Dday(date = today.toString()))) }) { Text("추가") }
            }
        }
        items(data.liveDdays.sortedBy { it.date }, key = { it.id }) { d ->
            Row(
                Modifier.fillMaxWidth().clickable { open(Screen.EditDday(d)) }.padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(d.title, style = T.bodyLarge)
                    parseDate(d.date)?.let {
                        Text(if (d.type == DdayType.YEARLY) "매년 ${it.monthValue}월 ${it.dayOfMonth}일" else longDate(it), style = T.bodySmall, color = Sub)
                    }
                }
                Text(d.headline(today), style = T.titleMedium)
            }
        }
    }
}

@Composable
fun Viewer(store: Store, photos: List<String>, index: Int, onBack: () -> Unit) {
    val pager = rememberPagerState(index.coerceIn(photos.indices)) { photos.size }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.Filled.Close, "닫기") }
            Text("${pager.currentPage + 1} / ${photos.size}", Modifier.weight(1f), style = T.bodyMedium, color = Sub)
            TextButton({
                val file = store.photo(photos[pager.currentPage])
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        try { Backup.saveToGallery(context, file); true } catch (_: IOException) { false }
                    }
                    Toast.makeText(context, if (ok) "갤러리에 저장했어요" else "저장하지 못했어요", Toast.LENGTH_SHORT).show()
                }
            }) { Text("갤러리에 저장") }
        }
        HorizontalPager(pager, Modifier.weight(1f)) { i ->
            Photo(photos[i], Modifier.fillMaxSize(), "사진 ${i + 1}", ContentScale.Fit)
        }
    }
}
