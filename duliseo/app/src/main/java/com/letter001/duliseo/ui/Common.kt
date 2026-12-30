package com.letter001.duliseo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.letter001.duliseo.R
import com.letter001.duliseo.store
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

val Ink = Color(0xFF191919)
val Sub = Color(0xFF767676)
val Line = Color(0xFFEDEDED)
val Field = Color(0xFFF6F6F6)
val Yellow = Color(0xFFFFD84D)
val Danger = Color(0xFFC6362B)

private val Pretendard = FontFamily(
    Font(R.font.pretendard_regular, FontWeight.Normal),
    Font(R.font.pretendard_semibold, FontWeight.SemiBold),
    Font(R.font.pretendard_bold, FontWeight.Bold),
)

private fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Pretendard, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

@Composable
fun DuliseoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink, onPrimary = Color.White,
            secondary = Ink, onSecondary = Color.White,
            background = Color.White, onBackground = Ink,
            surface = Color.White, onSurface = Ink, onSurfaceVariant = Sub,
            surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = Field,
            outline = Sub, outlineVariant = Line, error = Danger,
            inverseSurface = Ink, inverseOnSurface = Color.White, inversePrimary = Yellow,
        ),
        typography = Typography(
            displayLarge = type(64, 70, FontWeight.Bold),
            headlineLarge = type(28, 36, FontWeight.Bold),
            headlineMedium = type(24, 32, FontWeight.Bold),
            headlineSmall = type(20, 28, FontWeight.Bold),
            titleLarge = type(20, 28, FontWeight.Bold),
            titleMedium = type(17, 24, FontWeight.SemiBold),
            titleSmall = type(15, 22, FontWeight.SemiBold),
            bodyLarge = type(16, 24), bodyMedium = type(15, 22), bodySmall = type(13, 18),
            labelLarge = type(15, 20, FontWeight.SemiBold),
            labelMedium = type(13, 18, FontWeight.SemiBold),
            labelSmall = type(12, 16),
        ),
        content = content,
    )
}

val T @Composable get() = MaterialTheme.typography

fun longDate(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("yyyy년 M월 d일 (E)", Locale.KOREAN))

fun shortDate(d: LocalDate, today: LocalDate): String =
    if (d.year == today.year) "${d.monthValue}월 ${d.dayOfMonth}일" else "${d.year}년 ${d.monthValue}월 ${d.dayOfMonth}일"

@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = if (onBack == null) 24.dp else 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "뒤로") }
        Text(title, Modifier.weight(1f), style = if (onBack == null) T.headlineMedium else T.titleMedium)
        actions()
    }
}

@Composable
fun CheckCircle(checked: Boolean, label: String, onToggle: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .semantics { contentDescription = label }
            .toggleable(checked, role = Role.Checkbox) { onToggle() },
        contentAlignment = Alignment.Center,
    ) {
        val base = Modifier.size(24.dp).clip(CircleShape)
        Box(
            if (checked) base.background(Yellow) else base.border(1.5.dp, Color(0xFFBDBDBD), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = Ink)
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        selected = selected, onClick = onClick, shape = CircleShape,
        color = if (selected) Ink else Color.White,
        contentColor = if (selected) Color.White else Ink,
        border = if (selected) null else BorderStroke(1.dp, Line),
    ) { Text(text, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = T.labelMedium) }
}

@Composable
fun Photo(name: String, modifier: Modifier, label: String? = null, scale: ContentScale = ContentScale.Crop) {
    val store = LocalContext.current.store
    AsyncImage(store.photo(name), label, modifier, contentScale = scale)
}

@Composable
fun PhotoThumb(name: String, size: Int = 72) =
    Photo(name, Modifier.size(size.dp).clip(RoundedCornerShape(10.dp)).background(Field))

/** 왼쪽에 이름, 오른쪽에 값이 있는 설정 줄 */
@Composable
fun FieldRow(label: String, value: String, filled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = T.bodyLarge, color = Sub)
        Text(value, style = if (filled) T.titleSmall else T.bodyMedium, color = if (filled) Ink else Sub)
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) = HorizontalDivider(modifier, 1.dp, Line)

@Composable
fun Empty(title: String, body: String) {
    androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp)) {
        Text(title, style = T.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(body, style = T.bodyMedium, color = Sub)
    }
}

@Composable
fun Confirm(title: String, body: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body, style = T.bodyMedium) },
        confirmButton = { TextButton({ onDismiss(); onConfirm() }) { Text(action, color = Danger) } },
        dismissButton = { TextButton(onDismiss) { Text("취소") } },
        containerColor = Color.White,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickDate(initial: LocalDate, onClear: (() -> Unit)? = null, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    // DatePicker 는 UTC 자정 기준 밀리초를 쓴다.
    val state = rememberDatePickerState(initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    val colors = DatePickerDefaults.colors(containerColor = Color.White)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onDismiss()
            }) { Text("선택") }
        },
        dismissButton = {
            Row {
                if (onClear != null) TextButton({ onClear(); onDismiss() }) { Text("날짜 지우기") }
                TextButton(onDismiss) { Text("취소") }
            }
        },
        colors = colors,
    ) { DatePicker(state, colors = colors) }
}
