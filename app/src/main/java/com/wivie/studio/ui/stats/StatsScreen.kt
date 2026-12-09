package com.wivie.studio.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wivie.studio.ui.Bar
import com.wivie.studio.ui.IconBox
import com.wivie.studio.ui.ScoreRing
import com.wivie.studio.ui.SoftCard
import com.wivie.studio.ui.home.fmt10
import com.wivie.studio.ui.theme.C

private val StatsBg = Color(0xFFF4F4F8)
private val Track = Color(0xFFEBEBEB)
private val Line = Color(0xFFD946EF)
private val Teal = Color(0xFF10B981)

@Composable
fun StatsScreen(vm: StatsViewModel) {
    val s by vm.ui.collectAsStateWithLifecycle()
    LazyColumn(
        Modifier.fillMaxSize().background(StatsBg),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Thống kê", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = C.Ink,
                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
            )
        }
        item { SummaryCard(s) }
        item { TrendCard(s.trend) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Tile(Icons.Rounded.Check, Color(0xFF22C55E), fmt10(s.correct), "Điểm đúng · trên ${fmt10(s.outOf)} điểm", Modifier.weight(1f))
                Tile(Icons.Rounded.MenuBook, Line, "${s.done}", "Bài đã làm", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Tile(Icons.Rounded.GpsFixed, C.Orange, "${fmt10(s.ratio10)}/10", "Tỉ lệ đúng", Modifier.weight(1f))
                Tile(Icons.Rounded.EmojiEvents, Teal, "${fmt10(s.best)}/10", "Tốt nhất · ${s.bestLabel}", Modifier.weight(1f))
            }
        }
        item {
            Text(
                "Theo môn học", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = C.Sub,
                modifier = Modifier.padding(start = 6.dp, top = 6.dp)
            )
        }
        if (s.subjects.isEmpty()) {
            item {
                SoftCard(padding = 20.dp) {
                    Text(
                        "Chưa có bài nào được làm", fontSize = 13.sp, color = C.Sub,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            items(s.subjects) { SubjectCard(it) }
        }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun SummaryCard(s: StatsUi) {
    SoftCard(padding = 18.dp, radius = 26.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(s.avg, 78.dp, 7.dp, Track, 28)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = C.Orange, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.tier, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = C.Ink)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    buildAnnotatedString {
                        append("Cao nhất ")
                        withStyle(SpanStyle(color = Teal, fontWeight = FontWeight.Bold)) { append("${fmt10(s.best)}/10") }
                        append(" · Đã làm ")
                        withStyle(SpanStyle(color = C.Ink, fontWeight = FontWeight.Bold)) { append("${s.done}") }
                        append(" bài")
                    },
                    fontSize = 12.sp, color = C.Sub
                )
                Spacer(Modifier.height(8.dp))
                Bar((s.avg / 10).toFloat(), C.Orange, Track, 6.dp)
            }
        }
    }
}

@Composable
private fun TrendCard(points: List<Double>) {
    SoftCard(padding = 16.dp, radius = 26.dp) {
        Text("Xu hướng điểm số", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = C.Ink)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(60.dp), Alignment.Center) {
            if (points.size >= 2) TrendChart(points, Modifier.fillMaxSize())
            else Text("Làm ít nhất 2 bài để thấy xu hướng", fontSize = 12.sp, color = C.Sub)
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Cũ nhất", fontSize = 12.sp, color = C.Sub)
            Text("Gần nhất", fontSize = 12.sp, color = C.Sub)
        }
    }
}

/** Trục dọc cố định 0–10 để so sánh được giữa các lần làm. */
@Composable
private fun TrendChart(points: List<Double>, modifier: Modifier) {
    Canvas(modifier) {
        val padX = 6.dp.toPx()
        val padTop = 8.dp.toPx()
        val padBottom = 4.dp.toPx()
        val w = size.width - padX * 2
        val h = size.height - padTop - padBottom
        fun x(i: Int) = padX + w * i / (points.size - 1)
        fun y(v: Double) = padTop + h * (1f - (v / 10.0).toFloat().coerceIn(0f, 1f))

        val line = Path().apply {
            points.forEachIndexed { i, v -> if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v)) }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(x(points.lastIndex), size.height)
            lineTo(x(0), size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(Line.copy(alpha = 0.25f), Color.Transparent)))
        drawPath(line, Line, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val last = Offset(x(points.lastIndex), y(points.last()))
        drawCircle(Line.copy(alpha = 0.2f), 9.dp.toPx(), last)
        drawCircle(Line, 5.dp.toPx(), last)
    }
}

@Composable
private fun Tile(icon: ImageVector, color: Color, value: String, label: String, modifier: Modifier) {
    SoftCard(modifier, padding = 14.dp, radius = 24.dp) {
        IconBox(icon, color, Color.White, 27.dp, 16.dp, 8.dp)
        Spacer(Modifier.height(10.dp))
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = C.Ink)
        Text(label, fontSize = 11.sp, color = C.Sub)
    }
}

@Composable
private fun SubjectCard(s: SubjectStat) {
    SoftCard(padding = 14.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s.subject, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = C.Ink, modifier = Modifier.weight(1f))
            Text("${s.count} bài", fontSize = 11.sp, color = C.Sub)
            Spacer(Modifier.width(8.dp))
            val shape = RoundedCornerShape(50)
            Box(
                Modifier.clip(shape).background(C.OrangeSoft).border(1.dp, Color(0xFFF3C77A), shape)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) { Text("${fmt10(s.avg10)}/10", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = C.Orange) }
        }
        Spacer(Modifier.height(10.dp))
        Bar((s.avg10 / 10).toFloat(), C.Orange, Track, 6.dp)
    }
}
