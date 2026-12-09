package com.wivie.studio.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.wivie.studio.data.Repository
import com.wivie.studio.ui.authoring.AuthoringScreen
import com.wivie.studio.ui.authoring.AuthoringViewModel
import com.wivie.studio.ui.editor.EditorScreen
import com.wivie.studio.ui.editor.EditorViewModel
import com.wivie.studio.ui.home.HomeScreen
import com.wivie.studio.ui.home.HomeViewModel
import com.wivie.studio.ui.home.todayShort
import com.wivie.studio.ui.stats.StatsScreen
import com.wivie.studio.ui.stats.StatsViewModel
import com.wivie.studio.ui.theme.C
import kotlinx.coroutines.launch
import java.util.UUID

/** Các khu vực trong sidebar. (Đã bỏ "Ghi chú".) */
enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Trang chủ", Icons.Outlined.Home),
    STATS("Thống kê", Icons.Outlined.BarChart),
    HISTORY("Lịch sử", Icons.Outlined.Description),
    AUTHORING("Soạn bài", Icons.Outlined.EditNote),
    DOCS("Tài liệu", Icons.Outlined.Folder),
    PERSONALIZE("Cá nhân hóa", Icons.Outlined.Palette),
    SETTINGS("Cài đặt", Icons.Outlined.Settings)
}

@Composable
fun AppShell() {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    // id bài đang soạn (UUID mới = bài mới). null = đang ở màn thường.
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val homeVm: HomeViewModel = viewModel()
    val statsVm: StatsViewModel = viewModel()
    val authVm: AuthoringViewModel = viewModel()
    val soon = Toasts.soon()

    BackHandler(enabled = editing == null && (drawer.isOpen || tab != Tab.HOME)) {
        if (drawer.isOpen) scope.launch { drawer.close() } else tab = Tab.HOME
    }

    val ed = editing
    if (ed != null) {
        val app = LocalContext.current.applicationContext as Application
        val editorVm: EditorViewModel = viewModel(
            key = "editor-$ed",
            factory = viewModelFactory { initializer { EditorViewModel(app, ed) } }
        )
        EditorScreen(editorVm, onClose = { editing = null })
    } else {
        ModalNavigationDrawer(
            drawerState = drawer,
            drawerContent = {
                DrawerContent(tab) { picked ->
                    tab = picked
                    scope.launch { drawer.close() }
                }
            }
        ) {
            Column(Modifier.fillMaxSize()) {
                TopBar(todayShort(), onMenu = { scope.launch { drawer.open() } }, onAvatar = soon)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        Tab.HOME -> HomeScreen(homeVm) { tab = Tab.AUTHORING }
                        Tab.STATS -> StatsScreen(statsVm)
                        Tab.AUTHORING -> AuthoringScreen(
                            authVm,
                            onAdd = { editing = UUID.randomUUID().toString() },
                            onEdit = { editing = it }
                        )
                        else -> Placeholder(tab)
                    }
                }
            }
        }
    }
}

object Toasts {
    @Composable
    fun soon(): () -> Unit {
        val ctx = LocalContext.current
        return { android.widget.Toast.makeText(ctx, "Sắp có", android.widget.Toast.LENGTH_SHORT).show() }
    }
}

@Composable
private fun TopBar(date: String, onMenu: () -> Unit, onAvatar: () -> Unit) {
    Surface(color = Color.White) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Menu, "Menu", tint = C.Ink,
                modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onMenu)
            )
            Spacer(Modifier.width(14.dp))
            Box(
                Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFE879F9), Color(0xFFA855F7)))),
                contentAlignment = Alignment.Center
            ) {
                Text("L", color = Color.White, fontSize = 15.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic)
            }
            Spacer(Modifier.width(6.dp))
            Text(
                "Learnsy",
                style = TextStyle(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF22A06B), Color(0xFF9BB44A), Color(0xFFE8896B))),
                    fontFamily = FontFamily.Cursive, fontSize = 24.sp, fontWeight = FontWeight.Medium
                )
            )
            Spacer(Modifier.weight(1f))
            Text(date, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF4B5563))
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onAvatar)
                    .background(Brush.linearGradient(listOf(Color(0xFFE879F9), Color(0xFFA78BFA)))),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.EmojiEmotions, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}

@Composable
private fun DrawerContent(current: Tab, onPick: (Tab) -> Unit) {
    ModalDrawerSheet(
        drawerContainerColor = Color.White,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    ) {
        Column(Modifier.padding(horizontal = 13.dp)) {
            Text(
                "Menu", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = C.Ink,
                modifier = Modifier.padding(start = 7.dp, top = 20.dp, bottom = 16.dp)
            )
            Tab.entries.forEach { t -> DrawerItem(t, t == current) { onPick(t) } }
        }
    }
}

@Composable
private fun DrawerItem(tab: Tab, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.5.dp).height(47.dp).clip(CircleShape)
            .background(if (selected) C.PurpleSoft else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(tab.icon, null, tint = if (selected) C.Purple else Color(0xFF6B7280), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(13.dp))
        Text(
            tab.label, fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) C.Purple else C.Ink
        )
    }
}

@Composable
private fun Placeholder(tab: Tab) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().background(C.Bg).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Text(tab.label, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = C.Ink)
        Spacer(Modifier.height(6.dp))
        Text("Khu vực này làm ở bước sau.", fontSize = 13.sp, color = C.Sub)
        if (tab == Tab.SETTINGS) {
            Spacer(Modifier.height(24.dp))
            Text("Chỉ để thử giao diện", fontSize = 11.sp, color = C.Sub)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { scope.launch { Repository.get(ctx).addDemoResults() } }) { Text("Tạo dữ liệu thử") }
            TextButton(onClick = { scope.launch { Repository.get(ctx).clearResults() } }) { Text("Xóa dữ liệu thử") }
        }
    }
}
