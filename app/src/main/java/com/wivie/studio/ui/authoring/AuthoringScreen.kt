package com.wivie.studio.ui.authoring

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wivie.studio.data.LessonCodec
import com.wivie.studio.data.LessonSummary
import com.wivie.studio.ui.IconBox
import com.wivie.studio.ui.Toasts
import com.wivie.studio.ui.theme.C

private val Ink = Color(0xFF0F172A)
private val Border = Color(0xFFE3ECF7)

@Composable
fun AuthoringScreen(vm: AuthoringViewModel, onAdd: () -> Unit, onEdit: (String) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val f by vm.filters.collectAsStateWithLifecycle()
    val selecting by vm.selecting.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val soon = Toasts.soon()
    val ctx = LocalContext.current
    var confirmDelete by remember { mutableStateOf<List<String>?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFrom(uri)
    }
    LaunchedEffect(Unit) {
        vm.messages.collect { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
    }

    LazyColumn(
        Modifier.fillMaxSize().background(C.AdminBg),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Header(ui.totalLessons, ui.totalQuestions, onAdd) }
        item {
            if (selecting) {
                SelectionBar(
                    count = selected.size,
                    onAll = vm::selectAllVisible,
                    onDelete = { if (selected.isNotEmpty()) confirmDelete = selected.toList() },
                    onCancel = vm::cancelSelecting
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionChip(Icons.Outlined.CheckBox, "Chọn bài", vm::startSelecting)
                    ActionChip(Icons.Rounded.ArrowDownward, "Xuất HTML", soon)
                    ActionChip(Icons.Rounded.ArrowUpward, "Nhập JSON") {
                        picker.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }
                }
            }
        }
        item { SearchBox(f.query, vm::setQuery) }
        item { KindTabs(ui.tabs, vm::setKind) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ui.groups) { g -> GroupChip(g) { vm.setGroup(g.group) } }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                        .border(1.dp, Border, RoundedCornerShape(12.dp)).clickable(onClick = vm::toggleSort),
                    Alignment.Center
                ) { Icon(Icons.Rounded.SwapVert, null, tint = C.Sky, modifier = Modifier.size(18.dp)) }
            }
        }
        if (ui.items.isEmpty()) {
            item {
                Text(
                    "Chưa có bài nào ở đây.\nBấm \"Nhập JSON\" hoặc \"Thêm bài mới\".",
                    fontSize = 13.sp, color = C.Indigo, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                )
            }
        } else {
            items(ui.items, key = { it.id }) { l ->
                LessonCard(
                    item = l, selecting = selecting, checked = l.id in selected,
                    onClick = { if (selecting) vm.toggleSelected(l.id) else onEdit(l.id) },
                    onQc = { vm.toggleQc(l) },
                    onEdit = { onEdit(l.id) },
                    onPublish = { vm.togglePublished(l) },
                    onDuplicate = { vm.duplicate(l) },
                    onDelete = { confirmDelete = listOf(l.id) }
                )
            }
        }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }

    confirmDelete?.let { ids ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Xóa ${ids.size} bài?") },
            text = { Text("Bài và câu hỏi sẽ mất khỏi máy. Lịch sử làm bài vẫn được giữ.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(ids); confirmDelete = null }) { Text("Xóa", color = C.Red) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun Header(lessons: Int, questions: Int, onAdd: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Bài học", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            Text("$lessons bài · $questions câu hỏi", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Indigo)
        }
        Row(
            Modifier.shadow(8.dp, CircleShape, spotColor = C.Sky).clip(CircleShape).background(C.Sky)
                .clickable(onClick = onAdd).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Thêm bài mới", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun ActionChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.height(34.dp).clip(shape).background(Color.White).border(1.dp, Border, shape)
            .clickable(onClick = onClick).padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Ink, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink)
    }
}

@Composable
private fun SelectionBar(count: Int, onAll: () -> Unit, onDelete: () -> Unit, onCancel: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Color.White).border(1.dp, Border, shape)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Đã chọn $count", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
        TextButton(onClick = onAll) { Text("Chọn tất cả", fontSize = 12.sp) }
        TextButton(onClick = onDelete) { Text("Xóa", fontSize = 12.sp, color = C.Red) }
        TextButton(onClick = onCancel) { Text("Hủy", fontSize = 12.sp, color = C.Sub) }
    }
}

@Composable
private fun SearchBox(query: String, onChange: (String) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().height(42.dp).clip(shape).background(Color.White).border(1.dp, Border, shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Tìm kiếm bài tập...", color = Color(0xFF94A3B8), fontSize = 14.sp)
            BasicTextField(
                value = query, onValueChange = onChange, singleLine = true,
                textStyle = TextStyle(fontSize = 14.sp, color = Ink),
                cursorBrush = SolidColor(C.Sky), modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun KindTabs(tabs: List<TabItem>, onPick: (Kind) -> Unit) {
    val shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(tabs) { t ->
            Column(
                Modifier.clip(shape).background(if (t.selected) Color.White else Color(0xFFF5F9FF))
                    .border(1.dp, Border, shape).clickable { onPick(t.kind) }
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        t.kind.label, fontSize = 14.sp,
                        fontWeight = if (t.selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (t.selected) Ink else C.Indigo
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.clip(CircleShape).background(C.SkySoft).padding(horizontal = 7.dp, vertical = 1.dp)) {
                        Text("${t.count}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = C.Sky)
                    }
                }
                Box(Modifier.fillMaxWidth().height(3.dp).background(if (t.selected) C.Sky else Color.Transparent))
            }
        }
    }
}

@Composable
private fun GroupChip(g: GroupItem, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(if (g.selected) C.SkySoft else Color.White)
            .border(1.dp, if (g.selected) C.Sky else Border, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            g.group.label, fontSize = 13.sp,
            fontWeight = if (g.selected) FontWeight.Bold else FontWeight.Medium,
            color = if (g.selected) C.Sky else Ink
        )
        Spacer(Modifier.width(6.dp))
        Text("${g.count}", fontSize = 12.sp, color = if (g.selected) C.Sky else C.Indigo)
    }
}

/** Tag loại câu: (nhãn, nền, chữ). Nhãn do mình đặt — sửa ở đây nếu bạn muốn viết tắt khác. */
private fun tagStyle(type: String): Triple<String, Color, Color> = when (type) {
    "multiple" -> Triple("TN", Color(0xFFDCFCE7), Color(0xFF16A34A))
    "multi_select" -> Triple("NC", Color(0xFFCCFBF1), Color(0xFF0D9488))
    "true_false" -> Triple("ĐS", Color(0xFFDDEBFB), Color(0xFF6B8FBF))
    "fill_blank" -> Triple("ĐT", Color(0xFFFFEDD5), Color(0xFFEA580C))
    "rewrite" -> Triple("VL", Color(0xFFF3E8FF), Color(0xFF9333EA))
    else -> Triple("?", Color(0xFFF1F5F9), Color(0xFF64748B))
}

@Composable
private fun LessonCard(
    item: LessonSummary, selecting: Boolean, checked: Boolean,
    onClick: () -> Unit, onQc: () -> Unit, onEdit: () -> Unit,
    onPublish: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Color.White)
            .border(1.dp, if (checked) C.Sky else Color(0xFFE9EEF6), shape)
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selecting) {
            Box(
                Modifier.size(22.dp).clip(CircleShape)
                    .background(if (checked) C.Sky else Color.White)
                    .border(1.5.dp, if (checked) C.Sky else Color(0xFFCBD5E1), CircleShape),
                Alignment.Center
            ) { if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
            Spacer(Modifier.width(10.dp))
        }
        IconBox(Icons.Outlined.Description, Color(0xFFE6F1FD), Color(0xFF7BA7D9), 36.dp, 20.dp, 12.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                buildAnnotatedString {
                    append("${item.subject} · ${item.questionCount} câu · ")
                    withStyle(SpanStyle(color = if (item.published) C.Green else C.Sub, fontWeight = FontWeight.SemiBold)) {
                        append(if (item.published) "Đang chia sẻ" else "Đang ẩn")
                    }
                },
                fontSize = 11.sp, color = C.Sub, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            val tags = LessonCodec.parseSummary(item.typeSummary)
            if (tags.isNotEmpty()) {
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    tags.forEach { (type, n) ->
                        val (label, bg, fg) = tagStyle(type)
                        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(bg).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text("$n $label", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = fg)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        QcPill(item.qc, onQc)
        Spacer(Modifier.width(6.dp))
        Box {
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(Color(0xFFEEF0F4)).clickable { menu = true },
                Alignment.Center
            ) { Icon(Icons.Rounded.MoreHoriz, null, tint = Color(0xFF64748B), modifier = Modifier.size(15.dp)) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Sửa") }, onClick = { menu = false; onEdit() })
                DropdownMenuItem(text = { Text("Nhân bản") }, onClick = { menu = false; onDuplicate() })
                DropdownMenuItem(
                    text = { Text(if (item.published) "Ẩn khỏi Trang chủ" else "Chia sẻ lên Trang chủ") },
                    onClick = { menu = false; onPublish() }
                )
                DropdownMenuItem(text = { Text("Xóa", color = C.Red) }, onClick = { menu = false; onDelete() })
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(Modifier.size(24.dp).clip(CircleShape).background(C.SkySoft), Alignment.Center) {
            Icon(Icons.Rounded.ChevronRight, null, tint = C.Sky, modifier = Modifier.size(16.dp))
        }
    }
}

/** "QC" — chưa rõ ý nghĩa nên hiện là công tắc bật/tắt được lưu lại, chưa gắn hành vi nào. */
@Composable
private fun QcPill(on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(if (on) C.Sky else Color.White)
            .border(1.dp, if (on) C.Sky else Color(0xFFD5DCE6), CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.VerifiedUser, null, tint = if (on) Color.White else Color(0xFF64748B), modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(3.dp))
        Text("QC", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else Color(0xFF64748B))
    }
}
