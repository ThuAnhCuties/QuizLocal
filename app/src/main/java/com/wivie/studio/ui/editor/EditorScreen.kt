package com.wivie.studio.ui.editor

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wivie.studio.data.Question
import com.wivie.studio.ui.IconBox
import com.wivie.studio.ui.SoftCard
import com.wivie.studio.ui.Toasts
import com.wivie.studio.ui.theme.C
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Blue = Color(0xFF3B82F6)
private val Muted = Color(0xFF94A3B8)
private val PillBg = Color(0xFFF1F3F7)

private fun fmtTime(ms: Long): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(ms))

@Composable
fun EditorScreen(vm: EditorViewModel, onClose: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    val mode by vm.mode.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val soon = Toasts.soon()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var examOpen by rememberSaveable { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Pair<Int, Question>?>(null) }
    var delete by remember { mutableStateOf<Question?>(null) }
    var customSubject by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.load() }
    LaunchedEffect(Unit) { vm.messages.collect { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } }

    val close = { vm.flush(); onClose() }
    BackHandler(onBack = close)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportJson(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importQuestions(uri)
    }
    val saveJson = {
        val name = s.title.ifBlank { "bai-hoc" }.replace(Regex("[\\\\/:*?\"<>|]"), "_") + ".json"
        exportLauncher.launch(name)
    }

    Column(Modifier.fillMaxSize().background(C.AdminBg).imePadding()) {
        Toolbar(
            mode = mode, onMode = vm::setMode,
            questions = s.questions,
            onJump = { i ->
                vm.setMode(EditorMode.COMPOSE)
                expanded = s.questions[i].id
                scope.launch { listState.animateScrollToItem(i + 1) }
            },
            savedAt = s.lastSavedAt,
            onBack = close, onSaveJson = { saveJson() }, onSaveNow = vm::saveNow,
            onTool = { key ->
                when (key) {
                    "ai" -> Toast.makeText(ctx, "Cần mạng — chưa có trong bản offline", Toast.LENGTH_SHORT).show()
                    "json" -> saveJson()
                    else -> soon()
                }
            }
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (!s.loaded) {
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = C.Sky)
            } else when (mode) {
                EditorMode.COMPOSE -> LazyColumn(
                    state = listState, modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "info") {
                        InfoCard(
                            s = s, subjects = subjects, examOpen = examOpen, onExam = { examOpen = !examOpen },
                            onTitle = vm::setTitle, onSubject = vm::setSubject, onCustomSubject = { customSubject = true },
                            onKind = vm::setKind, onPassword = vm::setPassword, onTime = vm::setTimeLimit
                        )
                    }
                    itemsIndexed(s.questions, key = { _, q -> q.id }) { i, q ->
                        QuestionCard(
                            index = i + 1, q = q, expanded = expanded == q.id,
                            onToggle = { expanded = if (expanded == q.id) null else q.id },
                            onPreview = { preview = (i + 1) to q },
                            onDelete = { if (q.hasContent) delete = q else vm.removeQuestion(q.id) },
                            onChange = { f -> vm.updateQuestion(q.id, f) }
                        )
                    }
                    item(key = "add") {
                        var menu by remember { mutableStateOf(false) }
                        Box {
                            DashedButton("+  Thêm câu hỏi mới", C.Indigo, Color.Transparent) { menu = true }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                listOf(
                                    "multiple" to "Trắc nghiệm (TN)", "true_false" to "Đúng/Sai (ĐS)",
                                    "fill_blank" to "Điền chỗ trống (ĐT)", "rewrite" to "Viết lại câu (VL)"
                                ).forEach { (type, label) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = {
                                        menu = false
                                        val at = s.questions.size + 1
                                        expanded = vm.addQuestion(type)
                                        scope.launch { listState.animateScrollToItem(at) }
                                    })
                                }
                            }
                        }
                    }
                    item(key = "hint") { HintCard() }
                }
                EditorMode.IMPORT -> ImportPane(
                    onPickFile = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    onRecognize = vm::recognize
                )
                EditorMode.PREVIEW -> PreviewPane(s)
            }
        }
    }

    preview?.let { (n, q) ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("Câu $n · ${typeMeta(q.type).label}") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { QuestionPreviewBody(q) } },
            confirmButton = { TextButton(onClick = { preview = null }) { Text("Đóng") } }
        )
    }
    delete?.let { q ->
        AlertDialog(
            onDismissRequest = { delete = null },
            title = { Text("Xóa câu này?") },
            text = { Text(q.previewLine, maxLines = 3) },
            confirmButton = { TextButton(onClick = { vm.removeQuestion(q.id); delete = null }) { Text("Xóa", color = C.Red) } },
            dismissButton = { TextButton(onClick = { delete = null }) { Text("Hủy") } }
        )
    }
    if (customSubject) {
        var custom by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { customSubject = false },
            title = { Text("Môn học mới") },
            text = { Field(custom, { custom = it }, placeholder = "Tên môn") },
            confirmButton = {
                TextButton(onClick = { if (custom.isNotBlank()) vm.setSubject(custom); customSubject = false }) { Text("Thêm") }
            },
            dismissButton = { TextButton(onClick = { customSubject = false }) { Text("Hủy") } }
        )
    }
}

// ───────── thanh công cụ ─────────
@Composable
private fun Pill(bg: Color = PillBg, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(bg).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, content = content
    )
}

private data class ToolItem(val key: String, val title: String, val sub: String?, val color: Color, val icon: ImageVector)

private val TOOLS = listOf(
    ToolItem("ai", "AI Full", "Kiểm cả bài 1 lần", C.Sky, Icons.Rounded.AutoAwesome),
    ToolItem("dark", "Chế độ tối", null, Ink, Icons.Rounded.DarkMode),
    ToolItem("json", "Lưu JSON", null, Color(0xFF10B981), Icons.Rounded.Description),
    ToolItem("docx", "Xuất Word (.docx)", null, Blue, Icons.Rounded.Description),
    ToolItem("html", "Export HTML", null, Blue, Icons.Rounded.Download),
    ToolItem("merge", "Gộp câu hỏi", null, Color(0xFF10B981), Icons.Rounded.MergeType)
)

@Composable
private fun Toolbar(
    mode: EditorMode, onMode: (EditorMode) -> Unit,
    questions: List<Question>, onJump: (Int) -> Unit,
    savedAt: Long?, onBack: () -> Unit, onSaveJson: () -> Unit, onSaveNow: () -> Unit,
    onTool: (String) -> Unit
) {
    var modeMenu by remember { mutableStateOf(false) }
    var toolMenu by remember { mutableStateOf(false) }
    var jumpMenu by remember { mutableStateOf(false) }
    fun modeIcon(m: EditorMode) = when (m) {
        EditorMode.COMPOSE -> Icons.Rounded.Notes
        EditorMode.IMPORT -> Icons.Rounded.Download
        EditorMode.PREVIEW -> Icons.Rounded.Visibility
    }

    Surface(color = Color.White) {
        Column {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(PillBg).clickable(onClick = onBack), Alignment.Center) {
                    Icon(Icons.Rounded.ChevronLeft, "Quay lại", tint = C.Sub, modifier = Modifier.size(20.dp))
                }
                Box {
                    Pill(onClick = { modeMenu = true }) {
                        Icon(modeIcon(mode), null, tint = C.Sky, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(mode.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Sub)
                        Icon(Icons.Rounded.ArrowDropDown, null, tint = C.Sub, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = modeMenu, onDismissRequest = { modeMenu = false }) {
                        EditorMode.entries.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.label, fontWeight = if (m == mode) FontWeight.Bold else FontWeight.Medium, color = if (m == mode) C.Sky else Ink) },
                                leadingIcon = { Icon(modeIcon(m), null, tint = if (m == mode) C.Sky else C.Sub, modifier = Modifier.size(18.dp)) },
                                trailingIcon = { if (m == mode) Icon(Icons.Rounded.Check, null, tint = C.Sky, modifier = Modifier.size(18.dp)) },
                                onClick = { modeMenu = false; onMode(m) }
                            )
                        }
                    }
                }
                Box {
                    Pill(onClick = { toolMenu = true }) {
                        Icon(Icons.Rounded.Build, null, tint = C.Sky, modifier = Modifier.size(15.dp))
                        Icon(Icons.Rounded.ArrowDropDown, null, tint = C.Sub, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = toolMenu, onDismissRequest = { toolMenu = false }) {
                        TOOLS.forEach { t ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(t.title, fontWeight = FontWeight.SemiBold, color = t.color)
                                        if (t.sub != null) Text(t.sub, fontSize = 11.sp, color = C.Sub)
                                    }
                                },
                                leadingIcon = { Icon(t.icon, null, tint = t.color, modifier = Modifier.size(18.dp)) },
                                onClick = { toolMenu = false; onTool(t.key) }
                            )
                        }
                    }
                }
                Box {
                    Pill(bg = C.SkySoft, onClick = { jumpMenu = true }) {
                        Text("${questions.size} câu", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Sky)
                        Icon(Icons.Rounded.ArrowDropDown, null, tint = C.Sky, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = jumpMenu, onDismissRequest = { jumpMenu = false }) {
                        if (questions.isEmpty()) {
                            DropdownMenuItem(text = { Text("Chưa có câu nào", color = C.Sub) }, onClick = { jumpMenu = false })
                        }
                        questions.forEachIndexed { i, q ->
                            DropdownMenuItem(
                                text = { Text("Câu ${i + 1} · ${typeMeta(q.type).label} · ${q.previewLine}", maxLines = 1) },
                                onClick = { jumpMenu = false; onJump(i) }
                            )
                        }
                    }
                }
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFFFF1F1))
                        .border(1.dp, C.Red, CircleShape).clickable(onClick = onSaveJson),
                    Alignment.Center
                ) { Icon(Icons.Rounded.Save, "Lưu JSON", tint = C.Red, modifier = Modifier.size(16.dp)) }
                Row(
                    Modifier.clip(CircleShape).background(Color(0xFF22C55E)).clickable(onClick = onSaveNow)
                        .padding(start = 12.dp, end = 5.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        savedAt?.let(::fmtTime) ?: "--:--:--", color = Color.White, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)), Alignment.Center) {
                        Icon(Icons.Rounded.Save, null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
            HorizontalDivider(color = Border)
        }
    }
}

// ───────── thông tin bài ─────────
@Composable
private fun FormRow(label: String, labelIcon: ImageVector? = null, scroll: Boolean = false, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.width(66.dp), verticalAlignment = Alignment.CenterVertically) {
            if (labelIcon != null) {
                Icon(labelIcon, null, tint = C.Indigo, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
            }
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Indigo)
        }
        Box(Modifier.weight(1f).then(if (scroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier)) { content() }
    }
}

@Composable
private fun InfoCard(
    s: EditorState, subjects: List<String>, examOpen: Boolean, onExam: () -> Unit,
    onTitle: (String) -> Unit, onSubject: (String) -> Unit, onCustomSubject: () -> Unit,
    onKind: (String) -> Unit, onPassword: (String) -> Unit, onTime: (Int) -> Unit
) {
    var subjectMenu by remember { mutableStateOf(false) }
    SoftCard(padding = 16.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = C.Sky, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("TÊN BÀI HỌC", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = C.Sky, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(8.dp))
        Field(s.title, onTitle, placeholder = "Nhập tên bài học", bold = true)
        Spacer(Modifier.height(12.dp))

        FormRow("Môn học:") {
            Box {
                Pill(onClick = { subjectMenu = true }) {
                    Icon(Icons.Rounded.MenuBook, null, tint = C.Sub, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.subject, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Icon(Icons.Rounded.ArrowDropDown, null, tint = C.Sub, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = subjectMenu, onDismissRequest = { subjectMenu = false }) {
                    subjects.forEach { name ->
                        DropdownMenuItem(text = { Text(name) }, onClick = { subjectMenu = false; onSubject(name) })
                    }
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("Môn khác...", color = C.Sky) }, onClick = { subjectMenu = false; onCustomSubject() })
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        FormRow("Loại bài:", scroll = true) {
            Row(Modifier.clip(CircleShape).background(PillBg).padding(3.dp)) {
                listOf("normal" to "Bài học thường", "review" to "Ôn tập riêng", "new" to "Bài mới").forEach { (key, label) ->
                    val sel = s.kind == key
                    Box(
                        Modifier.clip(CircleShape).background(if (sel) Blue else Color.Transparent)
                            .clickable { onKind(key) }.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            label, fontSize = 12.sp, maxLines = 1,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = if (sel) Color.White else C.Indigo
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        FormRow("Mật khẩu:", labelIcon = Icons.Rounded.Lock) {
            Field(s.password, onPassword, placeholder = "Để trống = không cần mật khẩu")
        }
        Spacer(Modifier.height(10.dp))

        Pill(onClick = onExam) {
            Icon(Icons.Rounded.Tune, null, tint = C.Sub, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("Cài đặt đề thi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Sub)
            Icon(if (examOpen) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown, null, tint = C.Sub, modifier = Modifier.size(18.dp))
        }
        if (examOpen) {
            Spacer(Modifier.height(10.dp))
            Field(
                if (s.timeLimitMin == 0) "" else s.timeLimitMin.toString(),
                { v -> onTime(v.filter { it.isDigit() }.take(3).toIntOrNull() ?: 0) },
                label = "Thời gian làm bài (phút) — để trống = không giới hạn", placeholder = "0"
            )
        }
    }
}

@Composable
private fun DashedButton(text: String, color: Color, bg: Color, onClick: () -> Unit) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(bg).clickable(onClick = onClick)
            .drawBehind {
                drawRoundRect(
                    color, cornerRadius = CornerRadius(22.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = dash)
                )
            }
            .padding(vertical = 18.dp),
        Alignment.Center
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = color) }
}

@Composable
private fun HintCard() {
    SoftCard(padding = 14.dp, radius = 22.dp) {
        Row {
            IconBox(Icons.Rounded.LocalFlorist, Color(0xFFF1F8FF), Color(0xFF9CC7F0), 36.dp, 20.dp, 12.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                "Bài tự động lưu trên máy. Lưu JSON = lưu file để nhập lại sau • Tab Nhập = dán văn bản hoặc tải file JSON.",
                fontSize = 13.sp, color = C.Sub, lineHeight = 19.sp
            )
        }
    }
}

// ───────── chế độ Nhập ─────────
private val EXAMPLES = listOf(
    Triple("Đúng/Sai", Color(0xFF3B82F6), "Câu 1. Cho đoạn: \"...\"\na. Nội dung ý a. Đ\nb. Nội dung ý b. S"),
    Triple("Trắc nghiệm", C.Sky, "Câu 2. Ngô Quyền đánh trận nào?\nA. Bạch Đằng\nB. Chi Lăng\nC. Đống Đa\nD. Điện Biên Phủ\nAnswer: A"),
    Triple("Điền chỗ trống", Color(0xFFEA580C), "Câu 3. Ngô Quyền đánh quân ____ năm 938.\nAnswer: Nam Hán"),
    Triple("Viết lại câu (nhiều dòng)", Color(0xFF9333EA), "Câu 4. Bob is taller than Jack.\n→ Jack isn't\nĐáp án: as tall as Bob | not as tall as Bob\nGợi ý: as...as"),
    Triple("Viết lại câu (1 dòng)", Color(0xFF9333EA), "VL: Bob is taller than Jack. | Jack isn't | as tall as Bob ; not as tall as Bob | as...as\n(câu gốc | phần mở đầu | đáp án 1 ; đáp án 2 | gợi ý — gợi ý có thể bỏ)")
)

private const val PASTE_HELP =
    "Dán câu hỏi vào đây — hỗ trợ:\n\n• Đúng/Sai: Đoạn văn + a. ... S  b. ... Đ\n• Trắc nghiệm: Câu hỏi + A. ... B. ... Answer: A\n" +
        "• Điền chỗ trống: Câu có ___ + Answer: từ\n• Viết lại câu (1 dòng):\n  VL: câu gốc | phần mở đầu | đáp án 1 ; đáp án 2 | gợi ý\n" +
        "  VD: VL: Bob is taller than Jack. | Jack isn't | as tall as Bob"

@Composable
private fun ImportPane(onPickFile: () -> Unit, onRecognize: (String) -> Int) {
    var pasted by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SoftCard(padding = 16.dp, radius = 24.dp) {
            Row {
                IconBox(Icons.Rounded.Download, C.SkySoft, Blue, 44.dp, 22.dp, 14.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Upload file JSON", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Blue)
                    Text("Upload file .json đã lưu từ lần trước. Hỗ trợ nhiều format JSON phổ biến.", fontSize = 13.sp, color = C.Sub)
                }
            }
            Spacer(Modifier.height(12.dp))
            DashedButton("Chọn file JSON", Blue, Color(0xFFEAF4FF), onPickFile)
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF1F6FD)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Format hỗ trợ:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("• Array: [{type, question, options, correct}]", fontSize = 12.sp, color = C.Sub, fontFamily = FontFamily.Monospace)
                Text("• Object: {questions: [...]}", fontSize = 12.sp, color = C.Sub, fontFamily = FontFamily.Monospace)
                Text("• Nhiều tên field: question / content / câu_hỏi, answer / correct / key...", fontSize = 12.sp, color = C.Sub)
            }
        }
        SoftCard(padding = 16.dp, radius = 24.dp) {
            Row {
                IconBox(Icons.Rounded.Edit, C.SkySoft, C.Sky, 44.dp, 22.dp, 14.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Dán văn bản — nhận diện tự động", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = C.Sky)
                    Text("Dán từ sách, đề thi... Hệ thống tự phân tích, không cần mạng internet.", fontSize = 13.sp, color = C.Sub)
                }
            }
            Spacer(Modifier.height(12.dp))
            Field(pasted, { pasted = it }, placeholder = PASTE_HELP, minLines = 8)
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().clip(CircleShape).background(C.Sky)
                    .clickable { if (onRecognize(pasted) > 0) pasted = "" }.padding(vertical = 13.dp),
                Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Search, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Nhận diện & Thêm câu hỏi", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        SoftCard(padding = 16.dp, radius = 24.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Star, null, tint = C.Orange, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("VÍ DỤ ĐỊNH DẠNG VĂN BẢN", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981), letterSpacing = 1.sp)
            }
            EXAMPLES.forEach { (label, color, code) ->
                Spacer(Modifier.height(14.dp))
                Box(Modifier.clip(CircleShape).background(color.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    code, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Ink, lineHeight = 18.sp,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFFF3F5F8)).padding(12.dp)
                )
            }
        }
    }
}

// ───────── chế độ Xem ─────────
@Composable
private fun PreviewPane(s: EditorState) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SoftCard(padding = 16.dp, radius = 24.dp) {
                Text(s.title.ifBlank { "Bài chưa đặt tên" }, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text(
                    "${s.subject} · ${s.questions.size} câu" + if (s.timeLimitMin > 0) " · ${s.timeLimitMin} phút" else "",
                    fontSize = 13.sp, color = C.Indigo
                )
            }
        }
        if (s.questions.isEmpty()) {
            item {
                Text(
                    "Chưa có câu hỏi nào.", fontSize = 13.sp, color = C.Indigo, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                )
            }
        }
        itemsIndexed(s.questions, key = { _, q -> q.id }) { i, q ->
            val meta = typeMeta(q.type)
            SoftCard(padding = 14.dp, radius = 22.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Câu ${i + 1}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.clip(CircleShape).background(meta.soft).padding(horizontal = 8.dp, vertical = 2.dp)) {
                        Text(meta.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = meta.accent)
                    }
                }
                Spacer(Modifier.height(8.dp))
                QuestionPreviewBody(q)
            }
        }
    }
}
