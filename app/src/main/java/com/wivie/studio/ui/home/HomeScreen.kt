package com.wivie.studio.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wivie.studio.ui.*
import com.wivie.studio.ui.theme.C

@Composable
fun HomeScreen(vm: HomeViewModel, onOpenAuthoring: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val query by vm.queryText.collectAsStateWithLifecycle()
    val subject by vm.selectedSubject.collectAsStateWithLifecycle()
    val soon = Toasts.soon()
    val u = ui
    if (u == null) {
        Box(Modifier.fillMaxSize().background(C.Bg), Alignment.Center) { CircularProgressIndicator(color = C.Purple) }
    } else {
        HomeBody(u, query, subject, vm, soon, onOpenAuthoring)
    }
}

@Composable
private fun HomeBody(u: HomeUi, query: String, subject: String?, vm: HomeViewModel, soon: () -> Unit, onOpenAuthoring: () -> Unit) {
    var shuffle by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf(false) }
    LazyColumn(
        Modifier.fillMaxSize().background(C.Bg),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Greeting(u) }
        item { ProfileCard(u) }
        item { JourneyCard(u, soon) }
        u.next?.let { n -> item { NextCard(n, soon) } }
        item { SearchField(query, vm::setQuery) }
        item { Banners(soon, onOpenAuthoring) }
        item { SubjectChips(u.subjects, subject, vm::setSubject) }
        item { ToggleRow(shuffle, { shuffle = it }, typeFilter, { typeFilter = it }) }
        item { ListHeader(vm::toggleSort) }
        item { LessonList(u.lessons, soon) }
        item { GoalCard(u) }
        item { QuoteCard(u.quote) }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun Greeting(u: HomeUi) {
    Column(Modifier.padding(horizontal = 6.dp)) {
        Text(u.dateLong, fontSize = 12.sp, color = C.Sub, fontWeight = FontWeight.SemiBold)
        Text(u.greeting, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = C.Ink)
        Text("Duy trì nhịp học đều đặn", fontSize = 13.sp, color = C.Sub)
    }
}

@Composable
private fun ProfileCard(u: HomeUi) {
    SoftCard(brush = Brush.linearGradient(listOf(Color(0xFFFBE9FB), Color(0xFFFFF7F1))), padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(u.name, 56.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(u.name, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = C.Ink)
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFF8D9F5))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WorkspacePremium, null, tint = C.Purple, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(u.tier, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Purple)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ScoreRing(u.avg, 52.dp, 4.dp, Color(0xFFFFE6B8), 14)
                Spacer(Modifier.height(2.dp))
                Text("Điểm TB", fontSize = 11.sp, color = C.Sub)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox(Icons.Rounded.MenuBook, C.BlueSoft, C.Blue, "${u.done}", "Bài đã làm", Modifier.weight(1f))
            StatBox(Icons.Rounded.Star, C.OrangeSoft, C.Orange, "${fmt10(u.avg)}/10", "Điểm TB", Modifier.weight(1f))
            StatBox(Icons.Rounded.EmojiEvents, C.GreenSoft, C.Green, "${fmt10(u.best)}/10", "Cao nhất", Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatBox(icon: ImageVector, bg: Color, tint: Color, value: String, label: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(C.Chip).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconBox(icon, bg, tint, 26.dp, 16.dp, 8.dp)
        Spacer(Modifier.height(6.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = C.Ink)
        Text(label, fontSize = 11.sp, color = C.Sub)
    }
}

@Composable
private fun JourneyCard(u: HomeUi, soon: () -> Unit) {
    SoftCard(brush = Brush.verticalGradient(listOf(Color(0xFFFFF6E5), Color(0xFFFFFBF6))), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(C.OrangeSoft),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, null, tint = C.Orange, modifier = Modifier.size(16.dp))
                Text("${u.streak}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = C.Ink)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Hành trình · Cấp ${u.level}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.Ink)
                Spacer(Modifier.height(6.dp))
                Bar(u.levelProgress, C.Orange, Color(0xFFEDE7DD), 6.dp)
                Spacer(Modifier.height(4.dp))
                Text("${u.xp} XP", fontSize = 11.sp, color = C.Sub)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            u.week.forEach { d ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape)
                            .background(if (d.done) C.Orange else Color(0xFFEFEFF3))
                            .then(if (d.today && !d.done) Modifier.border(2.dp, Color(0xFFE9C98A), CircleShape) else Modifier),
                        Alignment.Center
                    ) {
                        if (d.done) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(d.label, fontSize = 11.sp, color = C.Sub)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(if (u.streakAlive) C.GreenSoft else C.RedSoft)
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Text(
                u.streakMsg, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                color = if (u.streakAlive) C.Green else C.Red
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("Thử thách hôm nay +50", true, Modifier.weight(1.15f), soon)
            PillButton("Ôn câu sai", false, Modifier.weight(1f), soon)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("100 XP", "500 XP", "1500 XP").forEach { t ->
                Box(Modifier.clip(CircleShape).background(C.Chip).padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Text(t, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = C.Ink)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Chia sẻ chuỗi của mình", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = C.Purple,
            modifier = Modifier.clickable(onClick = soon)
        )
    }
}

@Composable
private fun PillButton(text: String, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(40.dp).clip(CircleShape)
            .background(if (filled) C.Purple else Color(0xFFEDEDF2)).clickable(onClick = onClick),
        Alignment.Center
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (filled) Color.White else C.Sub, maxLines = 1)
    }
}

@Composable
private fun NextCard(n: NextHint, soon: () -> Unit) {
    SoftCard(Modifier.clickable(onClick = soon), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(C.Orange), Alignment.Center) {
                Icon(Icons.Rounded.GpsFixed, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(n.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.Ink)
                Text(n.detail, fontSize = 11.sp, color = C.Sub)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFFB4B4C0), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(14.dp)).background(C.Chip)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Search, null, tint = C.Sub, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Tìm bài học...", color = Color(0xFF9CA3AF), fontSize = 14.sp)
            BasicTextField(
                value = query, onValueChange = onChange, singleLine = true,
                textStyle = TextStyle(fontSize = 14.sp, color = C.Ink),
                cursorBrush = SolidColor(C.Purple), modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun Banners(soon: () -> Unit, onOpenAuthoring: () -> Unit) {
    val pager = rememberPagerState(pageCount = { 2 })
    Column {
        HorizontalPager(pager, pageSpacing = 10.dp) { page ->
            if (page == 0) Banner(
                Icons.Rounded.Headphones, "Luyện nghe", "Điền từ + nhận định Đúng/Sai/NM",
                listOf(Color(0xFFC026D3), Color(0xFFA21CAF)), soon
            ) else Banner(
                Icons.Rounded.EditNote, "Soạn bài mới", "Tự tạo câu hỏi ngay trên máy",
                listOf(Color(0xFF6366F1), Color(0xFF4F46E5)), onOpenAuthoring
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
            repeat(2) { i ->
                val sel = pager.currentPage == i
                Box(
                    Modifier.padding(horizontal = 2.dp).height(5.dp).width(if (sel) 18.dp else 5.dp)
                        .clip(CircleShape).background(if (sel) C.Purple else Color(0xFFE5C6EE))
                )
            }
        }
    }
}

@Composable
private fun Banner(icon: ImageVector, title: String, sub: String, colors: List<Color>, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.horizontalGradient(colors)).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(icon, Color.White.copy(alpha = 0.22f), Color.White, 34.dp, 20.dp, 12.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(sub, fontSize = 11.sp, color = Color.White.copy(alpha = 0.9f))
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SubjectChips(subjects: List<String>, selected: String?, onPick: (String?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Chip("Tất cả", selected == null) { onPick(null) } }
        items(subjects) { s -> Chip(s, selected == s) { onPick(s) } }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(29.dp).clip(CircleShape)
            .background(if (selected) Color(0xFFF8D9F5) else C.Chip)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        Alignment.Center
    ) {
        Text(
            label, fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) C.Purple else C.Ink
        )
    }
}

@Composable
private fun ToggleRow(shuffle: Boolean, onShuffle: (Boolean) -> Unit, types: Boolean, onTypes: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TogglePill(Icons.Rounded.Shuffle, "Trộn câu & đáp án", shuffle, onShuffle)
        TogglePill(null, "Loại câu", types, onTypes)
    }
}

@Composable
private fun TogglePill(icon: ImageVector?, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(C.Chip).clickable { onChange(!checked) }
            .padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = C.Ink, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = C.Ink)
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(width = 32.dp, height = 18.dp).clip(CircleShape)
                .background(if (checked) C.Purple else Color(0xFFBDBDC7))
        ) {
            Box(
                Modifier.align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(2.dp).size(14.dp).clip(CircleShape).background(Color.White)
            )
        }
    }
}

@Composable
private fun ListHeader(onSort: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Bài học", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = C.Sub, modifier = Modifier.padding(start = 6.dp))
        Box(Modifier.size(32.dp).clip(CircleShape).background(C.PurpleSoft).clickable(onClick = onSort), Alignment.Center) {
            Icon(Icons.Rounded.SwapVert, null, tint = C.Purple, modifier = Modifier.size(18.dp))
        }
    }
}

private val PALETTE = listOf(
    Color(0xFF29B6F6), Color(0xFF26A69A), Color(0xFFEF4444),
    Color(0xFF22C55E), Color(0xFF8B5CF6), Color(0xFFF97316)
)

@Composable
private fun LessonList(lessons: List<LessonItem>, onOpen: () -> Unit) {
    SoftCard(padding = 0.dp) {
        if (lessons.isEmpty()) {
            Text(
                "Chưa có bài nào", fontSize = 13.sp, color = C.Sub, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(24.dp)
            )
        } else {
            lessons.forEachIndexed { i, item ->
                if (i > 0) HorizontalDivider(Modifier.padding(start = 64.dp), color = C.Line)
                LessonRow(item, onOpen)
            }
        }
    }
}

@Composable
private fun LessonRow(item: LessonItem, onOpen: () -> Unit) {
    val done = item.lastScore10 != null
    val color = if (done) C.Green else PALETTE[Math.floorMod(item.subject.hashCode(), PALETTE.size)]
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(if (done) Icons.Rounded.Check else Icons.Rounded.MenuBook, color, Color.White, 36.dp, 20.dp, 12.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${item.subject} · ${item.count} câu", fontSize = 11.sp, color = C.Sub)
                if (item.lastScore10 != null) {
                    Text(" · ", fontSize = 11.sp, color = C.Sub)
                    val shape = RoundedCornerShape(8.dp)
                    Box(
                        Modifier.clip(shape).background(C.GreenSoft).border(1.dp, Color(0xFF86EFAC), shape)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) { Text("${fmt10(item.lastScore10)}/10", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = C.Green) }
                    Text(" · ${item.lastDate}", fontSize = 11.sp, color = C.Sub)
                }
            }
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFFB4B4C0), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun GoalCard(u: HomeUi) {
    val msg = if (u.todayDone >= u.goal) "Hoàn thành mục tiêu rồi!" else "Thêm một chút nữa thôi"
    SoftCard(padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBox(Icons.Rounded.GpsFixed, C.PurpleSoft, C.Purple, 40.dp, 22.dp, 14.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Mục tiêu hôm nay", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.Ink)
                Text("${u.todayDone}/${u.goal} bài · $msg", fontSize = 11.sp, color = C.Sub)
                Spacer(Modifier.height(6.dp))
                Bar(u.todayDone.toFloat() / u.goal.coerceAtLeast(1), C.Purple, Color(0xFFEDEDF2), 5.dp)
            }
            Spacer(Modifier.width(10.dp))
            Text(buildAnnotatedString {
                withStyle(SpanStyle(color = C.Purple, fontSize = 18.sp, fontWeight = FontWeight.Bold)) { append("${u.todayDone}") }
                withStyle(SpanStyle(color = C.Sub, fontSize = 12.sp)) { append("/${u.goal}") }
            })
        }
    }
}

@Composable
private fun QuoteCard(text: String) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Color(0xFFF8EEFB)).border(1.dp, Color(0xFFE9D5F0), shape).padding(14.dp)
    ) {
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = C.Ink)
        Spacer(Modifier.height(6.dp))
        Text("— Learnsy", fontSize = 10.sp, color = C.Sub, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
    }
}
