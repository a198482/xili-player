package com.xili.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xili.player.data.Settings
import com.xili.player.ui.AppState
import com.xili.player.ui.components.*
import com.xili.player.ui.theme.SurfaceCard
import com.xili.player.ui.theme.TextPrimary
import com.xili.player.ui.theme.TextSecondary
import com.xili.player.ui.theme.XiliGreenLight

@Composable
fun SettingsScreen(state: AppState, onSaved: () -> Unit) {
    BackHandler { state.back() }
    val context = LocalContext.current
    var vodUrl by remember { mutableStateOf(Settings.vodConfigUrl(context)) }
    var liveUrl by remember { mutableStateOf(Settings.liveUrl(context)) }
    var editing by remember { mutableIntStateOf(0) }

    Row(Modifier.fillMaxSize().padding(32.dp)) {
        Column(Modifier.width(480.dp)) {
            BrandLogo()
            Spacer(Modifier.height(24.dp))
            FieldBox("点播配置地址（TVBox JSON）", vodUrl, editing == 0) { editing = 0 }
            Spacer(Modifier.height(14.dp))
            FieldBox("直播源地址（M3U / TXT，可留空）", liveUrl, editing == 1) { editing = 1 }
            Spacer(Modifier.height(22.dp))
            PrimaryButton("保存并返回") {
                Settings.saveVodConfigUrl(context, vodUrl.trim())
                Settings.saveLiveUrl(context, liveUrl.trim())
                onSaved()
                state.back()
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "提示：点输入框后，用右侧键盘输入地址。\n点播配置兼容 TVBox 格式；直播源支持 M3U / TXT（#genre# 格式）。",
                color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp
            )
        }
        Spacer(Modifier.width(30.dp))
        TvKeyboard(onKey = { k ->
            when (k) {
                is KeyAction.Char -> { if (editing == 0) vodUrl += k.c else liveUrl += k.c }
                KeyAction.Delete -> {
                    if (editing == 0) vodUrl = vodUrl.dropLast(1) else liveUrl = liveUrl.dropLast(1)
                }
                KeyAction.Clear -> { if (editing == 0) vodUrl = "" else liveUrl = "" }
                KeyAction.Space -> { if (editing == 0) vodUrl += " " else liveUrl += " " }
                KeyAction.Confirm -> {}
            }
        })
    }
}

@Composable
private fun FieldBox(label: String, value: String, active: Boolean, onClick: () -> Unit) {
    Column {
        Text(label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SurfaceCard)
                .border(
                    1.5.dp,
                    if (active) XiliGreenLight else Color(0xFF2E3833),
                    RoundedCornerShape(10.dp)
                )
                .clickable(onClick = onClick)
                .padding(14.dp)
        ) {
            Text(
                if (value.isEmpty()) "点击后使用右侧键盘输入" else value,
                color = if (value.isEmpty()) TextSecondary else TextPrimary, fontSize = 15.sp
            )
        }
    }
}
