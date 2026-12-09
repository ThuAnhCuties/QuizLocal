package com.wivie.studio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wivie.studio.ui.home.fmt10
import com.wivie.studio.ui.theme.C

@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    brush: Brush? = null,
    padding: Dp = 16.dp,
    radius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(brush ?: SolidColor(Color.White))
            .border(1.dp, C.Line, shape)
            .padding(padding),
        content = content
    )
}

@Composable
fun Bar(progress: Float, color: Color, track: Color, height: Dp = 6.dp, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(color))
    }
}

@Composable
fun ScoreRing(avg: Double, diameter: Dp, stroke: Dp, track: Color, valueSp: Int, modifier: Modifier = Modifier) {
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val tl = Offset(s / 2, s / 2)
            val sz = Size(this.size.width - s, this.size.height - s)
            drawArc(track, -90f, 360f, false, tl, sz, style = Stroke(s))
            if (avg > 0) {
                drawArc(
                    C.Orange, -90f, (360.0 * avg / 10.0).toFloat().coerceIn(0f, 360f), false, tl, sz,
                    style = Stroke(s, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(fmt10(avg), color = C.Orange, fontSize = valueSp.sp, fontWeight = FontWeight.Bold)
            Text("/10", color = C.Sub, fontSize = (valueSp * 0.45f).sp)
        }
    }
}

@Composable
fun IconBox(
    icon: ImageVector, bg: Color, tint: Color,
    box: Dp = 40.dp, iconSize: Dp = 20.dp, radius: Dp = 14.dp, modifier: Modifier = Modifier
) {
    Box(modifier.size(box).clip(RoundedCornerShape(radius)).background(bg), Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun Avatar(name: String, diameter: Dp) {
    Box(
        Modifier.size(diameter).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFF0ABFC), Color(0xFFA78BFA)))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.trim().take(1).uppercase().ifEmpty { "?" }, color = Color.White,
            fontSize = (diameter.value * 0.42f).sp, fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun MiniSwitch(checked: Boolean, color: Color = C.Purple, modifier: Modifier = Modifier) {
    Box(
        modifier.size(width = 32.dp, height = 18.dp).clip(CircleShape)
            .background(if (checked) color else Color(0xFFBDBDC7))
    ) {
        Box(
            Modifier.align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(2.dp).size(14.dp).clip(CircleShape).background(Color.White)
        )
    }
}
