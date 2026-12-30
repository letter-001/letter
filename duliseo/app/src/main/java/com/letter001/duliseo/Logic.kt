package com.letter001.duliseo

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Upcoming(val ddayId: String, val title: String, val date: LocalDate, val daysLeft: Long)

fun parseDate(s: String?): LocalDate? = s?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/** 시작한 날을 1일로 센다. */
fun daysTogether(start: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(start, today) + 1

fun ddayText(daysLeft: Long) = when {
    daysLeft == 0L -> "D-DAY"
    daysLeft > 0 -> "D-$daysLeft"
    else -> "D+${-daysLeft}"
}

/** base 의 월일이 돌아오는, today 이후(당일 포함) 가장 가까운 날. 2월 29일은 평년에 28일로 본다. */
fun nextYearly(base: LocalDate, today: LocalDate): LocalDate {
    val thisYear = base.withYear(today.year)
    return if (thisYear < today) base.withYear(today.year + 1) else thisYear
}

fun Dday.upcoming(today: LocalDate): List<Upcoming> {
    val base = parseDate(date) ?: return emptyList()
    fun up(title: String, d: LocalDate) = Upcoming(id, title, d, ChronoUnit.DAYS.between(today, d))
    return when (type) {
        DdayType.ONCE -> if (base >= today) listOf(up(title, base)) else emptyList()
        DdayType.YEARLY -> listOf(up(title, nextYearly(base, today)))
        DdayType.SINCE -> {
            if (base > today) return listOf(up(title, base))
            val n = daysTogether(base, today)
            val hundred = (n + 99) / 100 * 100
            var year = nextYearly(base, today)
            if (year == base) year = base.plusYears(1)
            listOf(
                up("${hundred}일", base.plusDays(hundred - 1)),
                up("${year.year - base.year}주년", year),
            )
        }
    }
}

fun AppData.upcoming(today: LocalDate): List<Upcoming> =
    liveDdays.flatMap { it.upcoming(today) }.sortedBy { it.date }

/** 크게 보여 줄 문구. 함께한 날은 "431일", 나머지는 D-n. */
fun Dday.headline(today: LocalDate): String {
    val base = parseDate(date) ?: return ""
    return when (type) {
        DdayType.SINCE -> if (base <= today) "${daysTogether(base, today)}일" else ddayText(ChronoUnit.DAYS.between(today, base))
        DdayType.ONCE -> ddayText(ChronoUnit.DAYS.between(today, base))
        DdayType.YEARLY -> ddayText(ChronoUnit.DAYS.between(today, nextYearly(base, today)))
    }
}

/**
 * 두 기기의 데이터를 합친다. 같은 항목은 나중에 고친 쪽을 따르고,
 * 사진은 서로 다르게 넣었을 수 있으므로 양쪽 것을 모두 남긴다.
 */
fun merge(local: AppData, other: AppData): AppData {
    val entries = LinkedHashMap(local.entries.associateBy { it.id })
    for (o in other.entries) {
        val l = entries[o.id]
        entries[o.id] = if (l == null) o else {
            val (win, lose) = if (o.updatedAt > l.updatedAt) o to l else l to o
            if (win.deleted) win else win.copy(photos = (win.photos + lose.photos).distinct())
        }
    }
    val ddays = LinkedHashMap(local.ddays.associateBy { it.id })
    for (o in other.ddays) {
        val l = ddays[o.id]
        if (l == null || o.updatedAt > l.updatedAt) ddays[o.id] = o
    }
    return local.copy(entries = entries.values.toList(), ddays = ddays.values.toList())
}
