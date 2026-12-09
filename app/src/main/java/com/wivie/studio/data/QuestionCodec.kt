package com.wivie.studio.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Đọc JSON khá dễ tính (nhiều tên field) và ghi ra schema chuẩn của app. */
object QuestionCodec {
    private val TYPES = mapOf(
        "multiple" to "multiple", "mcq" to "multiple", "single" to "multiple", "choice" to "multiple",
        "tn" to "multiple", "trac_nghiem" to "multiple", "trắc nghiệm" to "multiple",
        "multi_select" to "multi_select", "multiple_response" to "multi_select", "multi" to "multi_select", "nc" to "multi_select",
        "true_false" to "true_false", "tf" to "true_false", "truefalse" to "true_false",
        "dung_sai" to "true_false", "ds" to "true_false", "đúng/sai" to "true_false",
        "fill_blank" to "fill_blank", "fill" to "fill_blank", "blank" to "fill_blank",
        "fill_in_blank" to "fill_blank", "dt" to "fill_blank", "dien_cho_trong" to "fill_blank",
        "rewrite" to "rewrite", "vl" to "rewrite", "viet_lai" to "rewrite"
    )
    private val TEXT = listOf("text", "question", "content", "câu_hỏi", "cau_hoi", "stem", "prompt", "passage", "q")
    private val EXPL = listOf("explanation", "giải_thích", "giai_thich", "explain")
    private val OPTS = listOf("options", "choices", "opts")
    private val CORRECT = listOf("correctIndex", "correctIndices", "correct_index", "correct", "answer", "key", "correct_answer", "correctAnswer")
    private val STMTS = listOf("statements", "items", "subs")
    private val ANSWERS = listOf("answers", "accepted", "answer", "correct_answer", "correctAnswer", "correct", "key", "đáp_án")
    private val PREFIX = listOf("prefix", "start", "beginning", "mở_đầu")
    private val HINT = listOf("hint", "gợi_ý", "goi_y")

    fun canonicalType(raw: String): String? = TYPES[raw.trim().lowercase()]

    // ───────── decode ─────────
    private fun str(o: JSONObject, keys: List<String>): String {
        for (k in keys) {
            if (o.has(k) && !o.isNull(k)) {
                val v = o.opt(k)
                if (v is String && v.isNotBlank()) return v.trim()
            }
        }
        return ""
    }

    private fun anyToString(e: Any?): String = if (e == null || e == JSONObject.NULL) "" else e.toString()

    private fun detectType(o: JSONObject): String {
        canonicalType(o.optString("type"))?.let { return it }
        return when {
            STMTS.any { o.optJSONArray(it) != null } -> "true_false"
            OPTS.any { o.has(it) } -> "multiple"
            PREFIX.any { o.has(it) } -> "rewrite"
            str(o, TEXT).contains("___") -> "fill_blank"
            else -> "multiple"
        }
    }

    private val LABEL = Regex("^[A-Ha-h][.)]\\s+")

    private fun options(o: JSONObject): Pair<List<String>, List<Int>> {
        for (k in OPTS) {
            val v = o.opt(k) ?: continue
            val texts = mutableListOf<String>()
            val flagged = mutableListOf<Int>()
            when (v) {
                is JSONArray -> for (i in 0 until v.length()) {
                    val e = v.opt(i)
                    if (e is JSONObject) {
                        texts += str(e, listOf("text", "content", "label", "value"))
                        if (listOf("correct", "isCorrect", "is_correct").any { e.optBoolean(it, false) }) flagged += i
                    } else texts += anyToString(e)
                }
                is JSONObject -> v.keys().asSequence().toList().sorted().forEach { texts += v.optString(it) }
                else -> continue
            }
            return texts.map { it.trim().replace(LABEL, "") } to flagged
        }
        return emptyList<String>() to emptyList()
    }

    private fun correctIdx(o: JSONObject, opts: List<String>, flagged: List<Int>): List<Int> {
        if (flagged.isNotEmpty()) return flagged
        for (k in CORRECT) {
            if (!o.has(k) || o.isNull(k)) continue
            val out = mutableListOf<Int>()
            fun add(v: Any?) {
                when (v) {
                    is Int -> out += v
                    is Long -> out += v.toInt()
                    is Double -> out += v.toInt()
                    is String -> {
                        val t = v.trim()
                        val byText = opts.indexOfFirst { it.trim().equals(t, ignoreCase = true) }
                        if (t.length == 1 && t[0].isLetter()) out += (t[0].uppercaseChar() - 'A')
                        else if (byText >= 0) out += byText
                        else t.split(',', ';', ' ').map { it.trim() }
                            .filter { it.length == 1 && it[0].isLetter() }
                            .forEach { out += (it[0].uppercaseChar() - 'A') }
                    }
                }
            }
            val v = o.opt(k)
            if (v is JSONArray) {
                for (i in 0 until v.length()) add(v.opt(i))
            } else add(v)
            val valid = out.filter { it in opts.indices }.distinct()
            if (valid.isNotEmpty()) return valid
        }
        return emptyList()
    }

    private fun truth(v: Any?): Boolean = when (v) {
        is Boolean -> v
        is Int -> v != 0
        is String -> v.trim().lowercase() in setOf("đ", "d", "đúng", "dung", "true", "t", "yes", "1")
        else -> false
    }

    private fun statements(o: JSONObject): List<Statement> {
        for (k in STMTS) {
            val a = o.optJSONArray(k) ?: continue
            val list = (0 until a.length()).map { i ->
                val e = a.opt(i)
                if (e is JSONObject) {
                    val key = listOf("answer", "truth", "correct", "value", "isTrue", "is_true").firstOrNull { e.has(it) }
                    Statement(str(e, listOf("text", "content", "statement")), if (key != null) truth(e.opt(key)) else false)
                } else Statement(anyToString(e), false)
            }
            if (list.isNotEmpty()) return list
        }
        return emptyList()
    }

    private fun answers(o: JSONObject): List<String> {
        for (k in ANSWERS) {
            if (!o.has(k) || o.isNull(k)) continue
            val v = o.opt(k)
            val list = when (v) {
                is JSONArray -> (0 until v.length()).map { anyToString(v.opt(it)).trim() }
                is String -> v.split("|", ";").map { it.trim() }
                else -> continue
            }.filter { it.isNotEmpty() }
            if (list.isNotEmpty()) return list
        }
        return emptyList()
    }

    fun decode(o: JSONObject): Question {
        val type = detectType(o)
        val id = anyToString(o.opt("id")).ifBlank { UUID.randomUUID().toString() }
        val text = str(o, TEXT)
        val expl = str(o, EXPL)
        return when (type) {
            "multiple", "multi_select" -> {
                val (opts, flagged) = options(o)
                val correct = correctIdx(o, opts, flagged)
                Question(id, type, text, options = opts, correct = if (type == "multiple") correct.take(1) else correct, explanation = expl)
            }
            "true_false" -> Question(id, type, text, statements = statements(o), explanation = expl)
            "fill_blank" -> Question(id, type, text, answers = answers(o).ifEmpty { listOf("") }, explanation = expl)
            else -> Question(
                id, "rewrite", text, answers = answers(o).ifEmpty { listOf("") },
                prefix = str(o, PREFIX), hint = str(o, HINT), explanation = expl
            )
        }
    }

    /** freshIds=true: cấp id mới (dùng khi thêm câu từ file vào bài đang có). Luôn đảm bảo id không trùng. */
    fun decodeAll(arr: JSONArray, skipBlank: Boolean, freshIds: Boolean): List<Question> {
        val seen = HashSet<String>()
        return (0 until arr.length())
            .mapNotNull { arr.optJSONObject(it) }
            .map { decode(it) }
            .filter { !skipBlank || it.hasContent }
            .map { q ->
                if (freshIds || !seen.add(q.id)) q.copy(id = UUID.randomUUID().toString()).also { seen.add(it.id) } else q
            }
    }

    /** Nhận mảng câu, hoặc { "questions": [...] }. Ném JSONException nếu không phải JSON. */
    fun parseJsonText(text: String): List<Question> {
        val t = text.trim().removePrefix("\uFEFF")
        val arr = if (t.startsWith("[")) JSONArray(t) else {
            val o = JSONObject(t)
            o.optJSONArray("questions") ?: o.optJSONArray("data") ?: JSONArray()
        }
        return decodeAll(arr, skipBlank = true, freshIds = true)
    }

    // ───────── encode ─────────
    fun encode(q: Question): JSONObject = JSONObject().apply {
        put("id", q.id)
        put("type", q.type)
        put("text", q.text)
        when (q.type) {
            "multiple" -> {
                put("options", JSONArray(q.options))
                put("correctIndex", q.correct.firstOrNull() ?: -1)
            }
            "multi_select" -> {
                put("options", JSONArray(q.options))
                put("correctIndices", JSONArray(q.correct))
            }
            "true_false" -> put("statements", JSONArray().also { a ->
                q.statements.forEach { a.put(JSONObject().put("text", it.text).put("answer", it.truth)) }
            })
            "fill_blank" -> put("answers", JSONArray(q.answers))
            "rewrite" -> {
                put("prefix", q.prefix)
                put("answers", JSONArray(q.answers))
                put("hint", q.hint)
            }
        }
        if (q.explanation.isNotBlank()) put("explanation", q.explanation)
    }

    fun encodeAll(list: List<Question>): JSONArray = JSONArray().also { a -> list.forEach { a.put(encode(it)) } }
}
