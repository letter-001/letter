package com.letter001.duliseo

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/** 주요 흐름을 눌러 보고, SHOT_DIR 이 있으면 화면을 PNG 로 남긴다. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "ko-w384dp-h824dp-xxhdpi")
class ScreenshotTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.now()
    private val rule = createAndroidComposeRule<MainActivity>()

    private val sample = object : ExternalResource() {
        override fun before() {
            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            val colors = listOf(0xFF9CC9E8 to 0xFFF6E3C5, 0xFFF2B8A0 to 0xFF8E7CC3, 0xFFB9D8A8 to 0xFF5E9C76, 0xFFFFE29A to 0xFFE89A6B)
            colors.forEachIndexed { i, (a, b) ->
                val bmp = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888)
                Canvas(bmp).drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, 600f, a.toInt(), b.toInt(), Shader.TileMode.CLAMP) })
                File(dir, "p$i.jpg").outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            }
            fun b(id: Int, t: String, c: String, planned: Long? = null, done: Long? = null, memo: String = "", photos: List<String> = emptyList()) =
                Entry("e$id", Kind.BUCKET, t, c, done != null, planned?.let { today.plusDays(it).toString() },
                    done?.let { today.minusDays(it).toString() }, memo, photos, id.toLong(), 1)
            val data = AppData(
                listOf(
                    b(1, "케이크 만들기", "일상", planned = 0), b(2, "섬 여행", "여행", planned = 17),
                    b(3, "별 보러 가기", "일상"), b(4, "서핑 배우기", "액티비티"), b(5, "캠핑 가기", "여행", memo = "텐트는 빌리기"),
                    b(6, "노을 보러 가기", "여행", done = 6, memo = "바람이 많이 불었지만 노을이 예뻤다.", photos = listOf("p0.jpg", "p1.jpg")),
                    b(7, "볼링 치기", "액티비티", done = 40, photos = listOf("p2.jpg")), b(8, "미술관 가기", "여행", done = 62),
                    Entry("e9", Kind.RECORD, "집에서 요리", date = today.minusDays(12).toString(), memo = "두 그릇씩 먹었다.", photos = listOf("p3.jpg"), createdAt = 9, updatedAt = 1),
                ),
                listOf(
                    Dday("d1", "우리 함께한 지", today.minusDays(430).toString(), DdayType.SINCE, true, 1),
                    Dday("d2", "생일", today.plusDays(23).toString(), DdayType.YEARLY, updatedAt = 1),
                ),
            )
            File(context.filesDir, "data.json").writeText(AppJson.encodeToString(AppData.serializer(), data))
        }
    }

    @get:Rule val chain: RuleChain = RuleChain.outerRule(sample).around(rule)

    private fun save(name: String, bmp: Bitmap) {
        val dir = System.getenv("SHOT_DIR") ?: return
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun shot(name: String) {
        rule.waitForIdle(); Thread.sleep(400); rule.waitForIdle()
        val view = rule.activity.window.decorView
        save(name, Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) })
    }

    private fun tab(name: String) = rule.onAllNodes(hasText(name)).onLast().performClick()

    @Test fun walkThrough() {
        val store = context.store
        rule.onNodeWithText("431일").assertExists()
        shot("1-home")

        tab("버킷"); shot("2-bucket")
        rule.onNodeWithContentDescription("버킷 추가").performClick()
        rule.onNodeWithContentDescription("같이 하고 싶은 일").performTextInput("자전거 타기")
        rule.onNodeWithText("저장").performClick()
        rule.onNodeWithText("자전거 타기").assertExists()
        assertTrue(store.data.value.buckets.any { it.title == "자전거 타기" })

        tab("기록"); shot("3-timeline")
        rule.onNodeWithText("노을 보러 가기").performClick(); shot("4-editor")
        rule.onNodeWithContentDescription("메모").performTextInput("또 가자. ")
        rule.onNodeWithContentDescription("뒤로").performClick()
        rule.onNodeWithText("저장하지 않고 나갈까요?").assertExists()
        rule.onNodeWithText("나가기").performClick()
        assertTrue(store.data.value.entries.none { "또 가자" in it.memo })

        tab("사진"); shot("5-photos")
        rule.onAllNodes(hasContentDescription("노을 보러 가기")).onFirst().performClick(); shot("6-viewer")
        rule.onNodeWithContentDescription("닫기").performClick()

        tab("홈")
        rule.onNodeWithText("우리 함께한 지").performClick(); shot("7-dday")
        rule.onNodeWithContentDescription("뒤로").performClick()
        rule.onNodeWithContentDescription("백업과 설정").performClick(); shot("8-backup")
    }

    @Test fun checkingOffersToAddMemory() {
        tab("버킷")
        rule.onAllNodes(androidx.compose.ui.test.isToggleable()).onFirst().performClick()
        rule.waitForIdle()
        assertEquals(today.toString(), context.store.data.value.entries.first { it.id == "e1" }.date)
        shot("9-checked")
        rule.onNodeWithText("사진·메모 남기기").performClick()
        rule.onNodeWithText("완료한 날").assertExists()
    }

    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    @Test fun widgetsRender() {
        val data = context.store.data.value
        fun widget(name: String, w: Int, h: Int, content: @androidx.compose.runtime.Composable () -> Unit) {
            val rv = runBlocking { GlanceRemoteViews().compose(context, DpSize(w.dp, h.dp), content = content) }.remoteViews
            val px = context.resources.displayMetrics.density
            // 목록이 있는 위젯은 AppWidgetHostView 안에서만 그려진다.
            val frame = AppWidgetHostView(context)
            frame.addView(rv.apply(context, frame))
            val (pw, ph) = (w * px).toInt() to (h * px).toInt()
            frame.measure(View.MeasureSpec.makeMeasureSpec(pw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(ph, View.MeasureSpec.EXACTLY))
            repeat(3) {
                frame.layout(0, 0, pw, ph)
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                frame.requestLayout()
                frame.measure(View.MeasureSpec.makeMeasureSpec(pw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(ph, View.MeasureSpec.EXACTLY))
            }
            frame.layout(0, 0, pw, ph)
            save(name, Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888).also { c -> Canvas(c).apply { drawColor(0xFF9FB4C7.toInt()); frame.draw(this) } })
        }
        widget("w1-dday", 160, 170) { com.letter001.duliseo.widget.DdayContent(context, data, today) }
        widget("w2-bucket", 330, 240) { com.letter001.duliseo.widget.BucketContent(context, data, today) }
    }
}
