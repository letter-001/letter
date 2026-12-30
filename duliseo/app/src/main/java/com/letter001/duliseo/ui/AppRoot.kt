package com.letter001.duliseo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.letter001.duliseo.AppJson
import com.letter001.duliseo.Dday
import com.letter001.duliseo.Entry
import com.letter001.duliseo.Kind
import com.letter001.duliseo.Store
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.time.LocalDate

/** 탭 위에 덮어서 여는 화면. 사진을 고르는 동안 앱이 정리돼도 돌아올 수 있게 저장된다. */
@Serializable
sealed interface Screen {
    @Serializable data class EditEntry(val entry: Entry) : Screen
    @Serializable data class EditDday(val dday: Dday) : Screen
    @Serializable data object Ddays : Screen
    @Serializable data object Settings : Screen
    @Serializable data class Viewer(val photos: List<String>, val index: Int) : Screen
}

private val StackSaver = Saver<List<Screen>, String>(
    save = { AppJson.encodeToString(it) },
    restore = { AppJson.decodeFromString<List<Screen>>(it) },
)

private val TABS = listOf("홈", "버킷", "기록", "사진")

@Composable
fun DuliseoApp(store: Store, requestedTab: Int? = null, onTabHandled: () -> Unit = {}) {
    val data by store.data.collectAsStateWithLifecycle()
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(Unit) { today = LocalDate.now(); onPauseOrDispose {} }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var stack by rememberSaveable(stateSaver = StackSaver) { mutableStateOf(emptyList()) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val holder = rememberSaveableStateHolder()
    val open = { s: Screen -> stack = stack + s }
    val back = { stack = stack.dropLast(1) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            // 쓰던 글이 있으면 그대로 두고, 아니면 위젯이 가리킨 탭을 연다.
            if (stack.none { it is Screen.EditEntry || it is Screen.EditDday }) {
                stack = emptyList()
                tab = requestedTab.coerceIn(TABS.indices)
            }
            onTabHandled()
        }
    }

    val toggle = { e: Entry ->
        store.toggle(e.id, today)
        if (!e.done) scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar("완료했어요", "사진·메모 남기기", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) {
                store.data.value.liveEntries.find { it.id == e.id }?.let { open(Screen.EditEntry(it)) }
            }
        }
        Unit
    }

    BackHandler(stack.isEmpty() && tab != 0) { tab = 0 }
    BackHandler(stack.isNotEmpty()) { back() }

    val top = stack.lastOrNull()
    if (top != null) {
        Box(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding()) {
            holder.SaveableStateProvider("screen${stack.size}") {
                when (top) {
                    is Screen.EditEntry -> EntryEditor(store, top.entry, data.categories, today, back) { photos, i ->
                        open(Screen.Viewer(photos, i))
                    }
                    is Screen.EditDday -> DdayEditor(store, top.dday, today, back)
                    Screen.Ddays -> DdayList(data, today, open, back)
                    Screen.Settings -> SettingsScreen(store, data, back)
                    is Screen.Viewer -> Viewer(store, top.photos, top.index, back)
                }
            }
        }
        // 닫힌 화면의 상태가 다음에 여는 화면으로 넘어가지 않게 한다.
        LaunchedEffect(stack.size) { holder.removeState("screen${stack.size + 1}") }
        return
    }
    LaunchedEffect(Unit) { holder.removeState("screen1") }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (tab != 0) FloatingActionButton(
                onClick = {
                    open(Screen.EditEntry(
                        if (tab == 1) Entry(kind = Kind.BUCKET) else Entry(kind = Kind.RECORD, date = today.toString())
                    ))
                },
                shape = CircleShape, containerColor = Ink, contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(2.dp, 2.dp, 2.dp, 2.dp),
            ) { Icon(Icons.Filled.Add, if (tab == 1) "버킷 추가" else "기록 추가") }
        },
        bottomBar = {
            Column(Modifier.background(Color.White).navigationBarsPadding()) {
                Hairline()
                Row(Modifier.fillMaxWidth().height(56.dp)) {
                    TABS.forEachIndexed { i, name ->
                        Box(
                            Modifier.weight(1f).height(56.dp)
                                .selectable(tab == i, role = Role.Tab) { tab = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(name, style = if (tab == i) T.titleSmall else T.bodyMedium, color = if (tab == i) Ink else Sub)
                        }
                    }
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(bottom = pad.calculateBottomPadding()).statusBarsPadding()) {
            holder.SaveableStateProvider("tab$tab") {
                when (tab) {
                    0 -> HomeTab(data, today, open, toggle) { tab = it }
                    1 -> BucketTab(data, today, open, toggle)
                    2 -> TimelineTab(data, open)
                    else -> PhotosTab(data, open)
                }
            }
        }
    }
}
