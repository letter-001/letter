package com.letter001.duliseo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.letter001.duliseo.AppData
import com.letter001.duliseo.Dday
import com.letter001.duliseo.DdayType
import com.letter001.duliseo.Entry
import com.letter001.duliseo.ddayText
import com.letter001.duliseo.headline
import com.letter001.duliseo.parseDate
import com.letter001.duliseo.upcoming
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val Side = 24.dp

@Composable
private fun SectionTitle(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = Side, end = 12.dp, top = 28.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f), style = T.titleMedium)
        if (action != null) TextButton(onAction) { Text(action, color = Sub, style = T.labelMedium) }
    }
}

@Composable
fun HomeTab(data: AppData, today: LocalDate, open: (Screen) -> Unit, toggle: (Entry) -> Unit, goTab: (Int) -> Unit) {
    val main = data.mainDday
    val upcoming = data.upcoming(today)
    val plans = data.todo(today).take(3)
    val photos = data.timeline.flatMap { e -> e.photos.map { it to e } }.take(8)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
        item {
            TopBar("둘이서") {
                IconButton({ open(Screen.Settings) }) { Icon(Icons.Outlined.Settings, "백업과 설정") }
            }
        }
        item {
            if (main != null) Column(
                Modifier.fillMaxWidth().clickable { open(Screen.EditDday(main)) }
                    .padding(horizontal = Side, vertical = 24.dp)
            ) {
                Text(main.title, style = T.bodyLarge, color = Sub)
                Text(main.headline(today), style = T.displayLarge)
                parseDate(main.date)?.let {
                    Text(longDate(it) + if (main.type == DdayType.SINCE) "부터" else "", style = T.bodyMedium, color = Sub)
                }
            } else Column(Modifier.padding(horizontal = Side, vertical = 24.dp)) {
                Text("며칠째 함께인가요?", style = T.headlineLarge)
                Spacer(Modifier.height(4.dp))
                Text("시작한 날을 넣으면 100일 단위와 기념일을 알아서 계산해요.", style = T.bodyMedium, color = Sub)
                Spacer(Modifier.height(16.dp))
                Button({
                    open(Screen.EditDday(Dday(title = "우리 함께한 지", date = today.toString(), type = DdayType.SINCE, main = true)))
                }) { Text("시작한 날 넣기") }
            }
        }
        if (photos.isNotEmpty()) item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Side),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                photos.forEach { (name, e) ->
                    Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClickLabel = e.title) { open(Screen.EditEntry(e)) }) {
                        PhotoThumb(name, 120)
                    }
                }
            }
        }

        item { SectionTitle("다가오는 날", if (data.liveDdays.isEmpty()) "추가" else "전체 보기") {
            open(if (data.liveDdays.isEmpty()) Screen.EditDday(Dday(date = today.toString())) else Screen.Ddays)
        } }
        if (upcoming.isEmpty()) item {
            Text("생일이나 여행 날짜를 넣어 두면 여기에 보여요.", Modifier.padding(horizontal = Side), style = T.bodyMedium, color = Sub)
        }
        items(upcoming.take(4)) { u ->
            Row(
                Modifier.fillMaxWidth().clickable {
                    data.liveDdays.find { it.id == u.ddayId }?.let { open(Screen.EditDday(it)) }
                }.padding(horizontal = Side, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(u.title, style = T.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(shortDate(u.date, today), style = T.bodySmall, color = Sub)
                }
                Text(ddayText(u.daysLeft), style = T.titleMedium)
            }
        }

        item {
            SectionTitle("버킷리스트", "전체 보기") { goTab(1) }
            if (data.buckets.isNotEmpty()) Row(
                Modifier.fillMaxWidth().padding(horizontal = Side), verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(Line)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(data.done.size / data.buckets.size.toFloat()).background(Yellow))
                }
                Spacer(Modifier.width(12.dp))
                Text("${data.buckets.size}개 중 ${data.done.size}개 완료", style = T.bodySmall, color = Sub)
            } else Text("같이 하고 싶은 일을 적어 보세요.", Modifier.padding(horizontal = Side), style = T.bodyMedium, color = Sub)
            Spacer(Modifier.height(8.dp))
        }
        items(plans, key = { it.id }) { BucketRow(it, today, { toggle(it) }) { open(Screen.EditEntry(it)) } }
    }
}

@Composable
private fun BucketRow(e: Entry, today: LocalDate, onToggle: () -> Unit, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(start = 12.dp, end = Side).heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckCircle(e.done, "${e.title} 완료", onToggle)
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(e.title, style = T.bodyLarge)
            val date = if (e.done) parseDate(e.date)?.let { shortDate(it, today) }
            else parseDate(e.planned)?.let { shortDate(it, today) + if (it < today) " 지남" else " 예정" }
            val sub = listOfNotNull(date, e.memo.lineSequence().first().ifBlank { null }).joinToString("  ")
            if (sub.isNotEmpty()) Text(sub, style = T.bodySmall, color = Sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        e.photos.firstOrNull()?.let { Spacer(Modifier.width(8.dp)); PhotoThumb(it, 44) }
    }
}

@Composable
fun BucketTab(data: AppData, today: LocalDate, open: (Screen) -> Unit, toggle: (Entry) -> Unit) {
    var showDone by rememberSaveable { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val current = category?.takeIf { it in data.categories }
    val todo = data.todo(today).filter { current == null || it.category == current }
    val done = data.done.filter { current == null || it.category == current }
    val list = if (showDone) done else todo

    Column {
        TopBar("버킷리스트")
        Row(Modifier.padding(horizontal = 12.dp)) {
            listOf(false to "할 것 ${todo.size}", true to "한 것 ${done.size}").forEach { (v, label) ->
                Box(
                    Modifier.heightIn(min = 48.dp).selectable(showDone == v, role = Role.Tab) { showDone = v }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = T.titleMedium, color = if (showDone == v) Ink else Sub) }
            }
        }
        if (data.categories.isNotEmpty()) Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Side, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Chip("전체", current == null) { category = null }
            data.categories.forEach { c -> Chip(c, current == c) { category = c } }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)) {
            if (list.isEmpty()) item {
                if (showDone) Empty("아직 완료한 게 없어요", "동그라미를 누르면 오늘 날짜로 체크돼요.")
                else Empty("남은 버킷이 없어요", "+ 버튼으로 같이 하고 싶은 일을 추가하세요.")
            }
            items(list, key = { it.id }) { BucketRow(it, today, { toggle(it) }) { open(Screen.EditEntry(it)) } }
        }
    }
}

private fun monthTitle(m: YearMonth) = "${m.year}년 ${m.monthValue}월"

@Composable
fun TimelineTab(data: AppData, open: (Screen) -> Unit) {
    val months = remember(data) { data.timeline.groupBy { YearMonth.from(LocalDate.parse(it.date)) } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        item { TopBar("기록") }
        if (months.isEmpty()) item { Empty("첫 기록을 남겨 보세요", "완료한 버킷도 날짜에 맞춰 여기에 모여요.") }
        months.forEach { (month, entries) ->
            item(key = month.toString()) {
                Text(monthTitle(month), Modifier.padding(start = Side, top = 24.dp, bottom = 8.dp), style = T.titleSmall, color = Sub)
            }
            items(entries, key = { it.id }) { e ->
                val d = LocalDate.parse(e.date)
                Row(Modifier.fillMaxWidth().clickable { open(Screen.EditEntry(e)) }.padding(horizontal = Side, vertical = 12.dp)) {
                    Column(Modifier.width(48.dp)) {
                        Text("${d.dayOfMonth}", style = T.headlineSmall)
                        Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN), style = T.bodySmall, color = Sub)
                    }
                    Column(Modifier.weight(1f).padding(top = 2.dp)) {
                        Text(e.title.ifBlank { "제목 없음" }, style = T.bodyLarge)
                        if (e.memo.isNotBlank()) Text(
                            e.memo, style = T.bodyMedium, color = Sub, maxLines = 3, overflow = TextOverflow.Ellipsis,
                        )
                        if (e.photos.isNotEmpty()) Row(
                            Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) { e.photos.forEach { PhotoThumb(it, 88) } }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotosTab(data: AppData, open: (Screen) -> Unit) {
    // 날짜 없는 버킷에 넣은 사진도 빠지지 않도록 맨 아래에 모은다.
    val groups = remember(data) {
        val dated = data.timeline.filter { it.photos.isNotEmpty() }
        val rest = data.liveEntries.filter { it.photos.isNotEmpty() && it !in dated }
        dated.groupBy { monthTitle(YearMonth.from(LocalDate.parse(it.date))) }.toList() +
            if (rest.isEmpty()) emptyList() else listOf("날짜 없음" to rest)
    }
    val all = remember(groups) { groups.flatMap { (_, es) -> es.flatMap { it.photos } } }
    LazyVerticalGrid(
        GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { TopBar("사진") }
        if (all.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            Empty("아직 사진이 없어요", "버킷이나 기록에 넣은 사진이 원본 그대로 여기에 모여요.")
        }
        groups.forEach { (title, entries) ->
            item(span = { GridItemSpan(maxLineSpan) }, key = title) {
                Text(title, Modifier.padding(start = Side, top = 20.dp, bottom = 10.dp), style = T.titleSmall, color = Sub)
            }
            val photos = entries.flatMap { e -> e.photos.map { it to e.title } }
            itemsIndexed(photos, key = { _, p -> p.first }) { _, (name, label) ->
                Photo(name, Modifier.aspectRatio(1f).background(Field).clickable { open(Screen.Viewer(all, all.indexOf(name))) }, label)
            }
        }
    }
}
