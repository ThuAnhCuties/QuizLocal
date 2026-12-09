package com.wivie.studio.ui.stats

import com.wivie.studio.data.ResultEntity

data class SubjectStat(val subject: String, val count: Int, val avg10: Double)

data class StatsUi(
    val avg: Double, val best: Double, val done: Int, val tier: String,
    val trend: List<Double>,
    val correct: Double, val outOf: Double, val ratio10: Double,
    val bestLabel: String, val subjects: List<SubjectStat>
)

private fun ResultEntity.score10() = if (total > 0) score / total * 10.0 else 0.0

private fun rate(x: Double) = when {
    x >= 9 -> "Xuất sắc"; x >= 8 -> "Giỏi"; x >= 6.5 -> "Khá"; x >= 5 -> "Trung bình"; else -> "Cần cố gắng"
}

/** results sắp mới → cũ. Hạng theo điểm TB: ≥9 Kim cương, ≥7 Vàng, ≥5 Bạc, còn lại Đồng. */
fun buildStatsUi(results: List<ResultEntity>): StatsUi {
    val scores = results.map { it.score10() }
    val avg = if (scores.isEmpty()) 0.0 else scores.average()
    val best = scores.maxOrNull() ?: 0.0
    val tier = when {
        results.isEmpty() -> "Chưa xếp hạng"
        avg >= 9 -> "Kim cương"; avg >= 7 -> "Vàng"; avg >= 5 -> "Bạc"; else -> "Đồng"
    }
    val correct = results.sumOf { it.score }
    val outOf = results.sumOf { it.total }
    return StatsUi(
        avg = avg, best = best, done = results.size, tier = tier,
        trend = results.take(12).reversed().map { it.score10() },
        correct = correct, outOf = outOf,
        ratio10 = if (outOf > 0) correct / outOf * 10 else 0.0,
        bestLabel = if (results.isEmpty()) "Chưa có dữ liệu" else rate(best),
        subjects = results.groupBy { it.subject.ifBlank { "Khác" } }
            .map { (s, rs) -> SubjectStat(s, rs.size, rs.map { it.score10() }.average()) }
            .sortedByDescending { it.count }
    )
}
