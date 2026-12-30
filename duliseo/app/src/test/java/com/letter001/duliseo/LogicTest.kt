package com.letter001.duliseo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    private fun d(s: String) = LocalDate.parse(s)
    private fun since(s: String) = Dday(title = "우리", date = s, type = DdayType.SINCE)

    @Test fun firstDayCountsAsOne() {
        assertEquals("1일", since("2026-01-01").headline(d("2026-01-01")))
        assertEquals("100일", since("2026-01-01").headline(d("2026-04-10")))
    }

    @Test fun sinceMakesHundredsAndAnniversaries() {
        val up = since("2026-01-01").upcoming(d("2026-04-10"))
        assertEquals(listOf("100일" to 0L, "1주년" to 266L), up.map { it.title to it.daysLeft })
        assertEquals("200일", since("2026-01-01").upcoming(d("2026-04-11")).first().title)
        assertEquals("1주년", since("2026-01-01").upcoming(d("2026-01-01"))[1].title)
    }

    @Test fun yearlyRollsOverAndHandlesLeapDay() {
        assertEquals(d("2027-12-25"), nextYearly(d("2000-12-25"), d("2026-12-26")))
        assertEquals(d("2026-12-25"), nextYearly(d("2000-12-25"), d("2026-12-25")))
        assertEquals(d("2027-02-28"), nextYearly(d("2024-02-29"), d("2026-12-31")))
    }

    @Test fun pastOnceDayLeavesUpcomingButStillCounts() {
        val x = Dday(title = "여행", date = "2026-12-01")
        assertTrue(x.upcoming(d("2026-12-31")).isEmpty())
        assertEquals("D+30", x.headline(d("2026-12-31")))
        assertEquals("D-DAY", x.headline(d("2026-12-01")))
    }

    @Test fun todoPutsUpcomingFirstAndOverdueLast() {
        val data = AppData(listOf("past" to "2026-07-18", "none" to null, "later" to "2027-01-10", "today" to "2026-12-31")
            .mapIndexed { i, (id, p) -> Entry(id = id, planned = p, createdAt = i.toLong()) })
        assertEquals(listOf("today", "later", "none", "past"), data.todo(d("2026-12-31")).map { it.id })
    }

    @Test fun mergeTakesNewerTextAndKeepsBothPhotos() {
        val a = Entry(id = "1", title = "옛날", photos = listOf("a.jpg"), updatedAt = 1)
        val b = a.copy(title = "새것", photos = listOf("b.jpg"), updatedAt = 2)
        val one = merge(AppData(listOf(a)), AppData(listOf(b))).entries.single()
        val two = merge(AppData(listOf(b)), AppData(listOf(a))).entries.single()
        assertEquals(one, two)
        assertEquals("새것", one.title)
        assertEquals(listOf("b.jpg", "a.jpg"), one.photos)
    }

    @Test fun mergeDoesNotReviveDeleted() {
        val a = Entry(id = "1", title = "x", photos = listOf("a.jpg"), updatedAt = 1)
        val gone = a.copy(photos = emptyList(), deleted = true, updatedAt = 2)
        assertTrue(merge(AppData(listOf(gone)), AppData(listOf(a))).liveEntries.isEmpty())
        assertTrue(merge(AppData(listOf(a)), AppData(listOf(gone))).liveEntries.isEmpty())
    }
}
