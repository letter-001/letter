package com.letter001.duliseo.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.letter001.duliseo.AppData
import com.letter001.duliseo.MainActivity
import com.letter001.duliseo.R
import com.letter001.duliseo.ddayText
import com.letter001.duliseo.headline
import com.letter001.duliseo.parseDate
import com.letter001.duliseo.store
import com.letter001.duliseo.upcoming
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

private val Ink = ColorProvider(Color(0xFF191919))
private val Sub = ColorProvider(Color(0xFF767676))

private fun open(context: Context, tab: Int) = actionStartActivity(
    Intent(context, MainActivity::class.java)
        .setAction("tab$tab")
        .putExtra(MainActivity.EXTRA_TAB, tab)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
)

private fun card() = GlanceModifier.fillMaxSize().appWidgetBackground()
    .background(Color.White).cornerRadius(22.dp)

class DdayWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(110.dp, 50.dp), DpSize(110.dp, 110.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = context.store.data.value
        provideContent { DdayContent(context, data, LocalDate.now()) }
    }
}

@Composable
fun DdayContent(context: Context, data: AppData, today: LocalDate) {
    val main = data.mainDday
    val next = data.upcoming(today).firstOrNull { main == null || it.title != main.title }
    val tall = LocalSize.current.height >= 100.dp
    Column(
        modifier = card().clickable(open(context, 0)).padding(horizontal = 16.dp, vertical = if (tall) 14.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            main != null -> {
                Text(main.title, maxLines = 1, style = TextStyle(color = Sub, fontSize = 13.sp))
                Text(main.headline(today), maxLines = 1,
                    style = TextStyle(color = Ink, fontSize = if (tall) 34.sp else 24.sp, fontWeight = FontWeight.Bold))
            }
            next == null -> Text("디데이를 추가해 주세요", style = TextStyle(color = Sub, fontSize = 14.sp))
        }
        if (next != null && (tall || main == null)) {
            if (main != null) Spacer(GlanceModifier.height(8.dp))
            Text(next.title, maxLines = 1, style = TextStyle(color = Sub, fontSize = 13.sp))
            Text(ddayText(next.daysLeft), maxLines = 1,
                style = TextStyle(color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium))
        }
    }
}

class BucketWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = context.store.data.value
        provideContent { BucketContent(context, data, LocalDate.now()) }
    }
}

@Composable
fun BucketContent(context: Context, data: AppData, today: LocalDate) {
    val todo = data.todo(today)
    Column(card().padding(start = 16.dp, end = 16.dp, top = 14.dp)) {
        Row(GlanceModifier.fillMaxWidth().clickable(open(context, 1)).padding(bottom = 6.dp)) {
            Text("버킷리스트", GlanceModifier.defaultWeight(),
                style = TextStyle(color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold))
            Text("${data.done.size} / ${data.buckets.size}", style = TextStyle(color = Sub, fontSize = 13.sp))
        }
        if (todo.isEmpty()) {
            Text("남은 항목이 없어요", GlanceModifier.padding(top = 8.dp), style = TextStyle(color = Sub, fontSize = 14.sp))
        } else LazyColumn(GlanceModifier.fillMaxSize()) {
            items(todo, itemId = { it.id.hashCode().toLong() }) { e ->
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        ImageProvider(R.drawable.widget_check), "${e.title} 완료하기",
                        GlanceModifier.size(40.dp).padding(8.dp)
                            .clickable(actionRunCallback<CheckAction>(actionParametersOf(CheckAction.ID to e.id))),
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    Text(e.title, GlanceModifier.defaultWeight().clickable(open(context, 1)), maxLines = 1,
                        style = TextStyle(color = Ink, fontSize = 15.sp))
                    parseDate(e.planned)?.let {
                        Text("${it.monthValue}.${it.dayOfMonth}", style = TextStyle(color = Sub, fontSize = 13.sp))
                    }
                }
            }
        }
    }
}

class CheckAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ID] ?: return
        // 위젯이 늦게 갱신된 사이 두 번 눌러도 다시 풀리지 않도록 남은 항목만 바꾼다.
        if (context.store.data.value.buckets.any { it.id == id && !it.done }) context.store.toggle(id)
    }

    companion object { val ID = ActionParameters.Key<String>("id") }
}

class DdayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = DdayWidget()
    override fun onUpdate(context: Context, m: android.appwidget.AppWidgetManager, ids: IntArray) {
        super.onUpdate(context, m, ids)
        scheduleMidnight(context)
    }
}

class BucketWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = BucketWidget()
}

/** 자정이 지나거나 시계, 시간대가 바뀌면 날짜를 다시 계산한다. */
class DayChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                updateWidgets(context)
                scheduleMidnight(context)
            } finally {
                pending.finish()
            }
        }
    }
}

fun scheduleMidnight(context: Context) {
    val at = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).plusSeconds(2)
    val pi = PendingIntent.getBroadcast(
        context, 0, Intent(context, DayChangeReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    context.getSystemService(AlarmManager::class.java)
        .setAndAllowWhileIdle(AlarmManager.RTC, at.toInstant().toEpochMilli(), pi)
}

suspend fun updateWidgets(context: Context) {
    DdayWidget().updateAll(context)
    BucketWidget().updateAll(context)
}

fun refreshWidgets(context: Context, scope: CoroutineScope) {
    scope.launch { updateWidgets(context) }
}
