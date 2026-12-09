package com.wivie.studio.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wivie.studio.data.Question
import com.wivie.studio.data.Statement
import com.wivie.studio.ui.MiniSwitch
import com.wivie.studio.ui.theme.C

internal val Ink = Color(0xFF0F172A)
internal val Border = Color(0xFFE3ECF7)
private val Muted = Color(0xFF94A3B8)

internal data class TypeMeta(val label: String, val accent: Color, val soft: Color, val icon: ImageVector)

internal fun typeMeta(type: String): TypeMeta = when (type) {
    "true_false" -> TypeMeta("ĐS", Color(0xFF3B82F6), Color(0xFFE3EEFF), Icons.Rounded.LocalFlorist)
    "multiple" -> TypeMeta("TN", C.Sky, Color(0xFFE0F2FE), Icons.Rounded.Favorite)
    "multi_select" -> TypeMeta("NC", Color(0xFF0D9488), Color(0xFFCCFBF1), Icons.Rounded.Checklist)
    "fill_blank" -> TypeMeta("ĐT", Color(0xFFEA580C), Color(0xFFFFEDD5), Icons.Rounded.EditNote)
    else -> TypeMeta("VL", Color(0xFF9333EA), Color(0xFFF3E8FF), Icons.Rounded.Autorenew)
}

// ───────── ô nhập chữ ─────────
@Composable
internal fun Field(
    value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    label: String? = null, placeholder: String = "", minLines: Int = 1, bold: Boolean = false
) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier) {
        if (label != null) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = C.Indigo, modifier = Modifier.padding(bottom = 4.dp, start = 2.dp))
        }
        Box(
            Modifier.fillMaxWidth().clip(shape).background(Color.White).border(1.dp, Border, shape)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (value.isEmpty()) Text(placeholder, color = Muted, fontSize = 14.sp)
            BasicTextField(
                value = value, onValueChange = onChange, minLines = minLines,
                textStyle = TextStyle(fontSize = 14.sp, color = Ink, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
                cursorBrush = SolidColor(C.Sky), modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CircleIcon(icon: ImageVector, tint: Color, bg: Color, onClick: () -> Unit) {
    Box(Modifier.size(26.dp).clip(CircleShape).background(bg).clickable(onClick = onClick), Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun AddLink(text: String, onClick: () -> Unit) {
    Text(
        text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.Sky,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

// ───────── thẻ câu hỏi ─────────
@Composable
internal fun QuestionCard(
    index: Int, q: Question, expanded: Boolean,
    onToggle: () -> Unit, onPreview: () -> Unit, onDelete: () -> Unit,
    onChange: ((Question) -> Question) -> Unit
) {
    val meta = typeMeta(q.type)
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (expanded) Color.White else Color(0xFFF2F5FA))
            .border(1.dp, Border, shape)
    ) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(meta.accent))
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(C.Sky), Alignment.Center) {
                Text("$index", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Row(
                Modifier.clip(CircleShape).background(meta.soft).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(meta.icon, null, tint = meta.accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(meta.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = meta.accent)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                q.previewLine, Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                color = Color(0xFF475569), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(6.dp))
            CircleIcon(Icons.Rounded.Visibility, Color(0xFF64748B), Color(0xFFEEF0F4), onPreview)
            Spacer(Modifier.width(6.dp))
            CircleIcon(Icons.Rounded.Close, C.Red, C.RedSoft, onDelete)
            Spacer(Modifier.width(2.dp))
            Icon(
                if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                null, tint = Muted, modifier = Modifier.size(20.dp)
            )
        }
        if (expanded) {
            Column(
                Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) { QuestionEditor(q, onChange) }
        }
    }
}

@Composable
private fun QuestionEditor(q: Question, onChange: ((Question) -> Question) -> Unit) {
    when (q.type) {
        "multiple", "multi_select" -> ChoiceEditor(q, onChange)
        "true_false" -> TrueFalseEditor(q, onChange)
        "fill_blank" -> FillEditor(q, onChange)
        else -> RewriteEditor(q, onChange)
    }
    Field(q.explanation, { v -> onChange { it.copy(explanation = v) } }, label = "Giải thích (không bắt buộc)", minLines = 2)
}

@Composable
private fun ChoiceEditor(q: Question, onChange: ((Question) -> Question) -> Unit) {
    val multi = q.type == "multi_select"
    Field(q.text, { v -> onChange { it.copy(text = v) } }, label = "Câu hỏi", placeholder = "Nhập câu hỏi...", minLines = 2)
    Text("Đáp án — chạm vào ô tròn để chọn đáp án đúng", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = C.Indigo)
    q.options.forEachIndexed { i, opt ->
        val on = i in q.correct
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(24.dp).clip(if (multi) RoundedCornerShape(7.dp) else CircleShape)
                    .background(if (on) C.Green else Color.White)
                    .border(1.5.dp, if (on) C.Green else Color(0xFFCBD5E1), if (multi) RoundedCornerShape(7.dp) else CircleShape)
                    .clickable {
                        onChange {
                            it.copy(correct = when {
                                !multi -> listOf(i)
                                on -> it.correct - i
                                else -> (it.correct + i).sorted()
                            })
                        }
                    },
                Alignment.Center
            ) { if (on) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(15.dp)) }
            Spacer(Modifier.width(8.dp))
            Text("${'A' + i}.", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.Indigo, modifier = Modifier.width(18.dp))
            Field(
                opt, { v -> onChange { it.copy(options = it.options.toMutableList().also { l -> l[i] = v }) } },
                Modifier.weight(1f), placeholder = "Đáp án ${'A' + i}"
            )
            if (q.options.size > 2) {
                Spacer(Modifier.width(6.dp))
                CircleIcon(Icons.Rounded.Close, C.Red, C.RedSoft) {
                    onChange {
                        it.copy(
                            options = it.options.filterIndexed { j, _ -> j != i },
                            correct = it.correct.filter { c -> c != i }.map { c -> if (c > i) c - 1 else c }
                        )
                    }
                }
            }
        }
    }
    if (q.options.size < 8) AddLink("+ Thêm đáp án") { onChange { it.copy(options = it.options + "") } }
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).clickable {
            onChange {
                if (multi) it.copy(type = "multiple", correct = it.correct.take(1))
                else it.copy(type = "multi_select")
            }
        }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiniSwitch(multi, C.Sky)
        Spacer(Modifier.width(8.dp))
        Text("Cho phép chọn nhiều đáp án", fontSize = 13.sp, color = Ink)
    }
}

@Composable
private fun TrueFalseEditor(q: Question, onChange: ((Question) -> Question) -> Unit) {
    Field(q.text, { v -> onChange { it.copy(text = v) } }, label = "Đoạn tư liệu", placeholder = "Nhập đoạn tư liệu...", minLines = 3)
    Text("Các ý — chọn Đ (đúng) hoặc S (sai)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = C.Indigo)
    q.statements.forEachIndexed { i, st ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${'a' + i}.", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.Indigo, modifier = Modifier.width(18.dp))
            Field(
                st.text, { v -> onChange { it.copy(statements = it.statements.toMutableList().also { l -> l[i] = st.copy(text = v) }) } },
                Modifier.weight(1f), placeholder = "Nội dung ý ${'a' + i}"
            )
            Spacer(Modifier.width(6.dp))
            TruthToggle(st.truth) { t -> onChange { it.copy(statements = it.statements.toMutableList().also { l -> l[i] = st.copy(truth = t) }) } }
            if (q.statements.size > 1) {
                Spacer(Modifier.width(6.dp))
                CircleIcon(Icons.Rounded.Close, C.Red, C.RedSoft) {
                    onChange { it.copy(statements = it.statements.filterIndexed { j, _ -> j != i }) }
                }
            }
        }
    }
    if (q.statements.size < 8) AddLink("+ Thêm ý") { onChange { it.copy(statements = it.statements + Statement()) } }
}

@Composable
private fun TruthToggle(truth: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.clip(CircleShape).background(Color(0xFFEEF1F6)).padding(2.dp)) {
        listOf(true to "Đ", false to "S").forEach { (v, label) ->
            val sel = truth == v
            Box(
                Modifier.clip(CircleShape)
                    .background(if (sel) (if (v) C.Green else C.Red) else Color.Transparent)
                    .clickable { onChange(v) }.padding(horizontal = 10.dp, vertical = 5.dp)
            ) { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else C.Sub) }
        }
    }
}

@Composable
private fun AnswerList(label: String, answers: List<String>, addLabel: String, onChange: (List<String>) -> Unit) {
    Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = C.Indigo)
    answers.forEachIndexed { i, a ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Field(a, { v -> onChange(answers.toMutableList().also { it[i] = v }) }, Modifier.weight(1f), placeholder = "Đáp án ${i + 1}")
            if (answers.size > 1) {
                Spacer(Modifier.width(6.dp))
                CircleIcon(Icons.Rounded.Close, C.Red, C.RedSoft) { onChange(answers.filterIndexed { j, _ -> j != i }) }
            }
        }
    }
    AddLink(addLabel) { onChange(answers + "") }
}

@Composable
private fun FillEditor(q: Question, onChange: ((Question) -> Question) -> Unit) {
    Field(q.text, { v -> onChange { it.copy(text = v) } }, label = "Câu có chỗ trống", placeholder = "Vd: Ngô Quyền đánh quân ___ năm 938.", minLines = 2)
    AddLink("Chèn chỗ trống ___") { onChange { it.copy(text = it.text + "___") } }
    AnswerList("Đáp án chấp nhận", q.answers, "+ Thêm đáp án khác") { l -> onChange { it.copy(answers = l) } }
}

@Composable
private fun RewriteEditor(q: Question, onChange: ((Question) -> Question) -> Unit) {
    Field(q.text, { v -> onChange { it.copy(text = v) } }, label = "Câu gốc", placeholder = "Vd: Bob is taller than Jack.", minLines = 2)
    Field(q.prefix, { v -> onChange { it.copy(prefix = v) } }, label = "Phần mở đầu", placeholder = "Vd: Jack isn't")
    AnswerList("Đáp án chấp nhận", q.answers, "+ Thêm đáp án khác") { l -> onChange { it.copy(answers = l) } }
    Field(q.hint, { v -> onChange { it.copy(hint = v) } }, label = "Gợi ý (không bắt buộc)", placeholder = "Vd: as...as")
}

// ───────── xem trước (mắt / chế độ Xem) ─────────
@Composable
internal fun QuestionPreviewBody(q: Question) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (q.text.isNotBlank()) Text(q.text, fontSize = 14.sp, color = Ink)
        else Text(q.previewLine, fontSize = 13.sp, color = Muted, fontStyle = FontStyle.Italic)
        when (q.type) {
            "multiple", "multi_select" -> q.options.forEachIndexed { i, o ->
                val ok = i in q.correct
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (ok) C.GreenSoft else Color(0xFFF1F5F9)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${'A' + i}.", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (ok) C.Green else C.Indigo, modifier = Modifier.width(22.dp))
                    Text(o.ifBlank { "(trống)" }, fontSize = 13.sp, color = Ink, modifier = Modifier.weight(1f))
                    if (ok) Icon(Icons.Rounded.Check, null, tint = C.Green, modifier = Modifier.size(16.dp))
                }
            }
            "true_false" -> q.statements.forEachIndexed { i, s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${'a' + i}. ${s.text.ifBlank { "(trống)" }}", fontSize = 13.sp, color = Ink, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text(if (s.truth) "Đ" else "S", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (s.truth) C.Green else C.Red)
                }
            }
            "fill_blank" -> Text("Đáp án: " + q.answers.filter { it.isNotBlank() }.joinToString(" | "), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Green)
            else -> {
                if (q.prefix.isNotBlank()) Text("→ ${q.prefix}", fontSize = 13.sp, fontStyle = FontStyle.Italic, color = Ink)
                Text("Đáp án: " + q.answers.filter { it.isNotBlank() }.joinToString(" | "), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Green)
                if (q.hint.isNotBlank()) Text("Gợi ý: ${q.hint}", fontSize = 12.sp, color = C.Sub)
            }
        }
        if (q.explanation.isNotBlank()) Text("Giải thích: ${q.explanation}", fontSize = 12.sp, color = C.Sub)
    }
}
