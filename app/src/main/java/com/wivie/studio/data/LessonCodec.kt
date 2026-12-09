package com.wivie.studio.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Đọc/ghi bài học dạng JSON và tóm tắt loại câu hỏi. */
object LessonCodec {
    /** "multiple:40,true_false:1" */
    fun summarize(qs: JSONArray): String {
        val m = linkedMapOf<String, Int>()
        for (i in 0 until qs.length()) {
            val t = QuestionCodec.canonicalType(qs.optJSONObject(i)?.optString("type").orEmpty()) ?: "multiple"
            m[t] = (m[t] ?: 0) + 1
        }
        return m.entries.joinToString(",") { "${it.key}:${it.value}" }
    }

    fun parseSummary(s: String): List<Pair<String, Int>> =
        s.split(",").mapNotNull {
            val p = it.split(":")
            if (p.size == 2) p[1].toIntOrNull()?.let { n -> p[0] to n } else null
        }

    /** Một bài: { "title", "subject", "questions": [...], "timeLimitMin"?, "kind"?, "published"?, "password"?, "id"? } */
    fun fromJson(o: JSONObject, stamp: Long): LessonEntity? {
        val raw = o.optJSONArray("questions") ?: return null
        val qs = QuestionCodec.decodeAll(raw, skipBlank = true, freshIds = false)
        if (qs.isEmpty()) return null
        val title = o.optString("title").ifBlank { o.optString("name") }.trim()
        if (title.isEmpty()) return null
        val arr = QuestionCodec.encodeAll(qs)
        val kind = o.optString("kind").takeIf { it in setOf("normal", "review", "new") } ?: "normal"
        return LessonEntity(
            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
            title = title,
            subject = o.optString("subject").ifBlank { "Khác" }.trim(),
            questionCount = qs.size,
            timeLimitMin = o.optInt("timeLimitMin", 0),
            questionsJson = arr.toString(),
            kind = kind,
            published = o.optBoolean("published", true),
            typeSummary = summarize(arr),
            password = o.optString("password"),
            createdAt = stamp, updatedAt = stamp
        )
    }

    /** Nhận: một bài, mảng bài, hoặc { "lessons": [...] }. Ném JSONException nếu không phải JSON. */
    fun parseAll(text: String, now: Long): List<LessonEntity> {
        val t = text.trim().removePrefix("\uFEFF")
        val objs: List<JSONObject> = if (t.startsWith("[")) {
            val a = JSONArray(t)
            (0 until a.length()).mapNotNull { a.optJSONObject(it) }
        } else {
            val o = JSONObject(t)
            val a = o.optJSONArray("lessons")
            if (a != null) (0 until a.length()).mapNotNull { a.optJSONObject(it) } else listOf(o)
        }
        return objs.mapIndexedNotNull { i, o -> fromJson(o, now - i) }
    }

    /** File "Lưu JSON" — nhập lại được bằng Nhập JSON ở danh sách bài. */
    fun exportJson(
        title: String, subject: String, kind: String, timeLimitMin: Int, password: String, questions: List<Question>
    ): String = JSONObject().apply {
        put("title", title)
        put("subject", subject)
        put("kind", kind)
        put("timeLimitMin", timeLimitMin)
        if (password.isNotBlank()) put("password", password)
        put("questions", QuestionCodec.encodeAll(questions))
    }.toString(2)
}
