package com.wivie.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object C {
    val Bg = Color(0xFFFBFAFD)
    val Ink = Color(0xFF111827)
    val Sub = Color(0xFF6B7280)
    val Line = Color(0xFFEDEBF2)
    val Chip = Color(0xFFF1F1F6)
    val Purple = Color(0xFFC026D3)
    val PurpleDeep = Color(0xFFA21CAF)
    val PurpleSoft = Color(0xFFFAE8FF)
    val Orange = Color(0xFFF59E0B)
    val OrangeSoft = Color(0xFFFFF1D6)
    val Blue = Color(0xFF3B82F6)
    val BlueSoft = Color(0xFFDBEAFE)
    val Green = Color(0xFF16A34A)
    val GreenSoft = Color(0xFFDCFCE7)
    val Red = Color(0xFFDC2626)
    val RedSoft = Color(0xFFFDE4E4)
    val Sky = Color(0xFF0EA5E9)
    val SkySoft = Color(0xFFE0F2FE)
    val AdminBg = Color(0xFFF0F7FF)
    val Indigo = Color(0xFF6B7AA1)
}

@Composable
fun LearnsyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = C.Purple, background = C.Bg, surface = Color.White, onSurface = C.Ink
        ),
        content = content
    )
}
