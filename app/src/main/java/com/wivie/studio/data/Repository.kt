package com.wivie.studio.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class Repository private constructor(ctx: Context) {
    private val db = AppDatabase.get(ctx)
    val lessons = db.lessons().observeSummaries()
    val results = db.results().observeAll()

    suspend fun addResult(r: ResultEntity) = db.results().insert(r)
    suspend fun clearResults() = db.results().clear()

    // ── Soạn bài ──
    suspend fun getLesson(id: String): LessonEntity? = db.lessons().byId(id)

    suspend fun saveLessonContent(e: LessonEntity) {
        val rows = db.lessons().updateContent(
            e.id, e.title, e.subject, e.questionCount, e.timeLimitMin, e.questionsJson,
            e.kind, e.typeSummary, e.password, e.updatedAt
        )
        if (rows == 0) db.lessons().upsert(e)
    }

    suspend fun deleteLessons(ids: List<String>) { if (ids.isNotEmpty()) db.lessons().delete(ids) }
    suspend fun setPublished(id: String, v: Boolean) = db.lessons().setPublished(id, v)
    suspend fun setQc(id: String, v: Boolean) = db.lessons().setQc(id, v)

    suspend fun duplicate(id: String) {
        val e = db.lessons().byId(id) ?: return
        val now = System.currentTimeMillis()
        db.lessons().upsert(
            e.copy(id = UUID.randomUUID().toString(), title = e.title + " (bản sao)", createdAt = now, updatedAt = now)
        )
    }

    /** Trả về số bài đã nhập. Ném JSONException nếu file không phải JSON. */
    suspend fun importJson(text: String): Int {
        val list = LessonCodec.parseAll(text, System.currentTimeMillis())
        if (list.isNotEmpty()) db.lessons().upsertAll(list)
        return list.size
    }

    /** Chỉ để thử giao diện (nút trong Cài đặt) — sẽ bỏ khi có màn làm bài thật. */
    suspend fun addDemoResults() {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        data class D(val id: String, val title: String, val score: Double, val total: Double, val daysAgo: Int)
        listOf(
            D("seed-1", "Tiếng Anh", 1.0, 3.0, 6), D("seed-1", "Tiếng Anh", 3.0, 3.0, 5),
            D("seed-2", "Vật Lý", 2.0, 2.0, 4), D("seed-1", "Tiếng Anh", 2.0, 3.0, 3),
            D("seed-2", "Vật Lý", 1.0, 2.0, 3), D("seed-3", "Sử", 1.0, 1.0, 2),
            D("seed-3", "Sử", 0.0, 1.0, 1), D("seed-1", "Tiếng Anh", 3.0, 3.0, 1)
        ).forEachIndexed { i, d ->
            db.results().insert(
                ResultEntity(
                    lessonId = d.id, lessonTitle = d.title, subject = d.title,
                    score = d.score, total = d.total, durationSec = 60,
                    finishedAt = now - d.daysAgo * day - i * 60_000L
                )
            )
        }
    }

    /** Lần đầu mở app: tạo vài bài mẫu để có gì đó hiển thị. */
    suspend fun seedIfEmpty() {
        if (db.lessons().count() > 0) return
        val now = System.currentTimeMillis()
        fun mc(id: Int, text: String, opts: List<String>, correct: Int) = JSONObject()
            .put("id", id).put("type", "multiple").put("text", text)
            .put("options", JSONArray(opts)).put("correctIndex", correct)

        fun lesson(i: Int, title: String, subject: String, qs: List<JSONObject>): LessonEntity {
            val arr = JSONArray(qs)
            return LessonEntity(
                id = "seed-$i", title = title, subject = subject, questionCount = qs.size,
                questionsJson = arr.toString(), typeSummary = LessonCodec.summarize(arr),
                createdAt = now - i, updatedAt = now - i
            )
        }
        listOf(
            lesson(1, "Tiếng Anh", "Tiếng Anh", listOf(
                mc(1, "Chọn dạng đúng: She ___ to school every day.", listOf("go", "goes", "going", "gone"), 1),
                mc(2, "Past simple của \"buy\" là gì?", listOf("buyed", "bought", "buys", "buying"), 1),
                mc(3, "Từ trái nghĩa với \"hot\"?", listOf("warm", "cold", "wet", "dry"), 1)
            )),
            lesson(2, "Vật Lý", "Vật Lý", listOf(
                mc(1, "Đơn vị của lực trong SI là gì?", listOf("Joule", "Watt", "Newton", "Pascal"), 2),
                mc(2, "Vận tốc ánh sáng trong chân không xấp xỉ?", listOf("3×10^5 m/s", "3×10^8 m/s", "3×10^6 m/s", "3×10^10 m/s"), 1)
            )),
            lesson(3, "Sử", "Lịch Sử", listOf(
                mc(1, "Chiến thắng Điện Biên Phủ diễn ra năm nào?", listOf("1945", "1954", "1968", "1975"), 1)
            ))
        ).forEach { db.lessons().upsert(it) }
    }

    companion object {
        @Volatile private var inst: Repository? = null
        fun get(ctx: Context): Repository = inst ?: synchronized(this) {
            inst ?: Repository(ctx.applicationContext).also { inst = it }
        }
    }
}

/** Hồ sơ một người dùng duy nhất — thay cho toàn bộ hệ thống đăng nhập cũ. */
object ProfileStore {
    private fun sp(c: Context) = c.applicationContext.getSharedPreferences("profile", Context.MODE_PRIVATE)
    fun name(c: Context): String = sp(c).getString("name", "Bạn") ?: "Bạn"
    fun setName(c: Context, v: String) = sp(c).edit().putString("name", v.trim().ifBlank { "Bạn" }).apply()
    fun goal(c: Context): Int = sp(c).getInt("daily_goal", 3)
    fun setGoal(c: Context, v: Int) = sp(c).edit().putInt("daily_goal", v.coerceIn(1, 50)).apply()
}
