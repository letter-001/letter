package com.letter001.duliseo

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.UUID

/** 날짜는 모두 ISO(yyyy-MM-dd) 문자열로 저장한다. */
@Serializable
data class Entry(
    val id: String = UUID.randomUUID().toString(),
    val kind: Kind = Kind.BUCKET,
    val title: String = "",
    val category: String = "",
    val done: Boolean = false,
    /** 버킷: 하기로 한 날 */
    val planned: String? = null,
    /** 버킷: 실제로 한 날 / 기록: 기록한 날 */
    val date: String? = null,
    val memo: String = "",
    val photos: List<String> = emptyList(),
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val deleted: Boolean = false,
)

@Serializable
enum class Kind { BUCKET, RECORD }

@Serializable
data class Dday(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val date: String = "",
    val type: DdayType = DdayType.ONCE,
    /** 홈과 위젯에 크게 보이는 날 */
    val main: Boolean = false,
    val updatedAt: Long = 0,
    val deleted: Boolean = false,
)

@Serializable
enum class DdayType {
    /** 그날을 1일로 세고, 100일 단위와 매년 기념일을 자동으로 만든다. */
    SINCE,
    ONCE,
    YEARLY,
}

@Serializable
data class AppData(
    val entries: List<Entry> = emptyList(),
    val ddays: List<Dday> = emptyList(),
    val lastBackupAt: Long = 0,
) {
    val liveEntries get() = entries.filter { !it.deleted }
    val liveDdays get() = ddays.filter { !it.deleted }
    val buckets get() = liveEntries.filter { it.kind == Kind.BUCKET }
    val categories get() = buckets.map { it.category }.filter { it.isNotBlank() }.distinct()
    val mainDday get() = liveDdays.filter { it.main }.maxByOrNull { it.updatedAt }

    /** 남은 버킷: 다가오는 날짜 순, 날짜 없는 것, 날짜가 지나 버린 것 순서 */
    fun todo(today: LocalDate): List<Entry> {
        val t = today.toString()
        return buckets.filter { !it.done }.sortedWith(
            compareBy<Entry> { e -> when { e.planned == null -> 1; e.planned >= t -> 0; else -> 2 } }
                .thenBy { it.planned ?: "" }.thenBy { it.createdAt }
        )
    }
    val done get() = buckets.filter { it.done }
        .sortedWith(compareByDescending<Entry> { it.date ?: "" }.thenByDescending { it.createdAt })

    /** 날짜가 있는 기록과 이룬 버킷을 최신순으로 */
    val timeline get() = liveEntries
        .filter { it.date != null && (it.kind == Kind.RECORD || it.done) }
        .sortedWith(compareByDescending<Entry> { it.date }.thenByDescending { it.createdAt })
}
