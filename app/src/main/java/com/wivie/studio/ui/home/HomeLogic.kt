package com.wivie.studio.ui.home

import com.wivie.studio.data.LessonSummary
import com.wivie.studio.data.ResultEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

enum class SortMode { NEWEST, AZ }

data class DayDot(val label: String, val done: Boolean, val today: Boolean)
data class LessonItem(
    val id: String, val title: String, val subject: String, val count: Int,
    val lastScore10: Double?, val lastDate: String?
)
data class NextHint(val title: String, val detail: String)

data class HomeUi(
    val name: String, val greeting: String, val dateLong: String, val dateShort: String,
    val done: Int, val avg: Double, val best: Double, val tier: String,
    val xp: Int, val level: Int, val levelProgress: Float,
    val streak: Int, val streakMsg: String, val streakAlive: Boolean, val week: List<DayDot>,
    val todayDone: Int, val goal: Int, val next: NextHint?,
    val subjects: List<String>, val lessons: List<LessonItem>, val quote: String
)

private fun dowLong(d: DayOfWeek) = when (d) {
    DayOfWeek.MONDAY -> "Thứ Hai"; DayOfWeek.TUESDAY -> "Thứ Ba"; DayOfWeek.WEDNESDAY -> "Thứ Tư"
    DayOfWeek.THURSDAY -> "Thứ Năm"; DayOfWeek.FRIDAY -> "Thứ Sáu"; DayOfWeek.SATURDAY -> "Thứ Bảy"
    DayOfWeek.SUNDAY -> "Chủ Nhật"
}

private fun dowShort(d: DayOfWeek) = when (d) {
    DayOfWeek.MONDAY -> "T2"; DayOfWeek.TUESDAY -> "T3"; DayOfWeek.WEDNESDAY -> "T4"
    DayOfWeek.THURSDAY -> "T5"; DayOfWeek.FRIDAY -> "T6"; DayOfWeek.SATURDAY -> "T7"
    DayOfWeek.SUNDAY -> "CN"
}

private val QUOTES = listOf(
    "mỗi ngày học một chút là tiến bộ rồi!",
    "sai một câu hôm nay, đúng một câu ngày mai.",
    "đều đặn quan trọng hơn học thật nhiều.",
    "chỉ cần bắt đầu là đã đi được nửa đường.",
    "ôn lại câu sai là cách nhớ lâu nhất."
)

fun fmt10(x: Double): String =
    if (x == Math.rint(x)) x.toInt().toString() else String.format(Locale.US, "%.1f", x)

/** XP mỗi lượt làm bài: 10 + tối đa 50 theo phần trăm đúng. Cấp = XP / 200 + 1. */
fun buildHomeUi(
    allLessons: List<LessonSummary>,
    results: List<ResultEntity>,   // đã sắp mới → cũ
    query: String,
    subject: String?,
    sort: SortMode,
    name: String,
    goal: Int,
    now: LocalDateTime = LocalDateTime.now()
): HomeUi {
    val lessons = allLessons.filter { it.published && it.questionCount > 0 }
    val zone = ZoneId.systemDefault()
    fun day(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    fun r10(r: ResultEntity) = if (r.total > 0) r.score / r.total * 10.0 else 0.0

    val today = now.toLocalDate()
    val scores = results.map(::r10)
    val avg = if (scores.isEmpty()) 0.0 else scores.average()
    val best = scores.maxOrNull() ?: 0.0
    val xp = results.sumOf { 10 + Math.round(r10(it) * 5).toInt() }
    val level = xp / 200 + 1
    val levelProgress = (xp % 200) / 200f
    val tier = when { level < 15 -> "Đồng"; level < 30 -> "Bạc"; else -> "Vàng" }

    val studied = results.map { day(it.finishedAt) }.toSet()
    var d = if (today in studied) today else today.minusDays(1)
    var streak = 0
    while (d in studied) { streak++; d = d.minusDays(1) }
    val todayDone = results.count { day(it.finishedAt) == today }
    val week = (6 downTo 0).map { i ->
        val dt = today.minusDays(i.toLong())
        DayDot(dowShort(dt.dayOfWeek), dt in studied, i == 0)
    }
    val streakMsg = when {
        todayDone > 0 -> "Tuyệt! Bạn đang giữ chuỗi $streak ngày."
        streak > 0 -> "Học 1 bài hôm nay để giữ chuỗi $streak ngày!"
        else -> "Học 1 bài hôm nay để bắt đầu chuỗi!"
    }

    val byLesson = results.groupBy { it.lessonId }

    // Gợi ý "Tiếp theo": bài đã làm có điểm TB thấp nhất (< 80%), nếu không thì bài chưa làm
    val weakest = lessons.mapNotNull { l ->
        val rs = byLesson[l.id] ?: return@mapNotNull null
        val pct = rs.map { r -> if (r.total > 0) r.score / r.total * 100 else 0.0 }.average()
        Triple(l, pct, rs.size)
    }.minByOrNull { it.second }
    val next = when {
        weakest != null && weakest.second < 80 -> NextHint(
            "Tiếp theo: ôn lại ${weakest.first.title}",
            "Điểm TB ${Math.round(weakest.second)}% qua ${weakest.third} lần — làm thêm để lên tay nhé"
        )
        else -> lessons.firstOrNull { it.id !in byLesson }?.let {
            NextHint("Tiếp theo: ${it.title}", "Bài mới chưa làm — thử ngay nhé")
        }
    }

    val q = query.trim().lowercase()
    val filtered = lessons
        .filter { subject == null || it.subject == subject }
        .filter { q.isEmpty() || it.title.lowercase().contains(q) }
        .let { if (sort == SortMode.AZ) it.sortedBy { l -> l.title.lowercase() } else it }
    val fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
    val items = filtered.map { l ->
        val last = byLesson[l.id]?.firstOrNull()
        LessonItem(
            l.id, l.title, l.subject, l.questionCount,
            last?.let(::r10), last?.let { day(it.finishedAt).format(fmt) }
        )
    }

    val greeting = when (now.hour) {
        in 5..10 -> "Chào buổi sáng"; in 11..12 -> "Chào buổi trưa"
        in 13..17 -> "Chào buổi chiều"; else -> "Chào buổi tối"
    }
    return HomeUi(
        name = name, greeting = greeting,
        dateLong = "${dowLong(today.dayOfWeek)}, ${today.dayOfMonth} Tháng ${today.monthValue}",
        dateShort = "${dowLong(today.dayOfWeek)}, ${today.format(fmt)}",
        done = results.size, avg = avg, best = best, tier = tier,
        xp = xp, level = level, levelProgress = levelProgress,
        streak = streak, streakMsg = streakMsg, streakAlive = todayDone > 0, week = week,
        todayDone = todayDone, goal = goal, next = next,
        subjects = lessons.map { it.subject }.distinct().sorted(), lessons = items,
        quote = "$name ơi, ${QUOTES[today.dayOfYear % QUOTES.size]}"
    )
}

fun todayShort(): String {
    val t = java.time.LocalDate.now()
    return "${dowLong(t.dayOfWeek)}, ${t.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))}"
}
