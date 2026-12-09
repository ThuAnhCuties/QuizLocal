package com.wivie.studio.data

import java.util.UUID

data class Statement(val text: String = "", val truth: Boolean = true)

/**
 * Một câu hỏi. type:
 *  multiple (TN) · multi_select (nhiều đáp án) · true_false (ĐS: đoạn tư liệu + các ý a,b,c,d)
 *  fill_blank (ĐT) · rewrite (VL: viết lại câu)
 */
data class Question(
    val id: String = UUID.randomUUID().toString(),
    val type: String = "multiple",
    val text: String = "",                       // TN: câu hỏi · ĐS: đoạn tư liệu · ĐT: câu có ___ · VL: câu gốc
    val options: List<String> = emptyList(),     // TN / nhiều đáp án
    val correct: List<Int> = emptyList(),        // chỉ số đáp án đúng
    val statements: List<Statement> = emptyList(), // ĐS
    val answers: List<String> = emptyList(),     // ĐT / VL: các đáp án được chấp nhận
    val prefix: String = "",                     // VL: phần mở đầu
    val hint: String = "",                       // VL: gợi ý
    val explanation: String = ""
) {
    val hasContent: Boolean
        get() = text.isNotBlank() || options.any { it.isNotBlank() } || statements.any { it.text.isNotBlank() } ||
            answers.any { it.isNotBlank() } || prefix.isNotBlank() || hint.isNotBlank() || explanation.isNotBlank()

    val previewLine: String
        get() = text.replace('\n', ' ').trim().ifEmpty {
            if (type == "true_false") "(Chưa nhập đoạn tư liệu...)" else "(Chưa nhập câu hỏi...)"
        }

    companion object {
        fun blank(type: String): Question = when (type) {
            "true_false" -> Question(type = type, statements = List(4) { Statement() })
            "fill_blank", "rewrite" -> Question(type = type, answers = listOf(""))
            else -> Question(type = type, options = List(4) { "" })
        }
    }
}
